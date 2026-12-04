package avicit.form.agentmarket.dify.service;

import avicit.form.agentmarket.dify.config.DifyConfig;
import avicit.form.agentmarket.dto.AgentChatAttachment;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;
import java.util.*;
import java.util.List;

// bean 名显式指定：避免与内网其他项目的 avicit.Dify.* 同名类（DifyService）撞 bean 名
@Service("agentMarketDifyService")
public class DifyService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DifyService.class);

    /** 是否运行在容器内（决定 host.docker.internal 是否可用） */
    private static final boolean RUNNING_IN_DOCKER = new java.io.File("/.dockerenv").exists();

    /**
     * 是否跳过 Dify 的 HTTPS 证书校验（内网自签名证书场景）。
     *
     * <p>默认关闭。确实使用自签证书时用启动参数打开：{@code -Ddify.tls.insecure=true}
     * 或环境变量 {@code DIFY_TLS_INSECURE=true}。仅作用于 Dify 调用，不影响其它 HTTPS 请求。</p>
     */
    private static final boolean TLS_INSECURE = Boolean.parseBoolean(
            System.getProperty("dify.tls.insecure",
                    System.getenv().getOrDefault("DIFY_TLS_INSECURE", "false")));

    /**
     * Dify 读超时（毫秒）。<b>0 表示不设上限</b>，这也是默认值。
     *
     * <p>为什么要不设上限：大模型（尤其内网自建模型）的单次生成耗时不可预估，
     * 按固定毫秒数掐断会把「答得慢」误报成「网络异常」，而且答案往往已经生成完毕，
     * 白白丢掉一次有效结果。交互何时结束交给用户（界面上的「停止生成」）。</p>
     *
     * <p>仍保留开关：确有需要收紧的环境可用 {@code -Ddify.read-timeout-ms=600000}
     * 或环境变量 {@code DIFY_READ_TIMEOUT_MS} 覆盖。建连超时不走这个开关。</p>
     */
    private static final int READ_TIMEOUT_MS = resolveReadTimeout();

    /**
     * 附件上传超时（毫秒）。
     *
     * <p>与对话不同：上传是「一锤子」请求，长时间无响应通常意味着网络/Dify 侧异常，
     * 因此保留有限超时，避免前端一直转圈。</p>
     */
    private static final int UPLOAD_TIMEOUT_MS = 120000;

    /** 解析读超时配置，非法值一律回落到 0（不限制） */
    private static int resolveReadTimeout() {
        String raw = System.getProperty("dify.read-timeout-ms",
                System.getenv().getOrDefault("DIFY_READ_TIMEOUT_MS", "0"));
        try {
            int value = Integer.parseInt(raw.trim());
            return value < 0 ? 0 : value;
        } catch (Exception e) {
            return 0;
        }
    }

    private static volatile javax.net.ssl.SSLSocketFactory INSECURE_FACTORY;

    /**
     * 流式调用 Dify（按智能体绑定的 appKey/baseUrl），结果通过 SSE 转发给前端。
     *
     * <p>只保留带参版本：智能体市场里每个智能体都有自己的 Dify 应用，
     * 全局默认 appKey 的旧重载已无调用方，随调试入口一并移除。</p>
     */
    public void streamChat(String appKey, String baseUrl, String question, HttpServletResponse response) {
        HttpURLConnection conn = null;
        BufferedReader reader = null;
        PrintWriter writer = null;
        String endpoint = null;

        try {
            String resolvedBaseUrl = resolveBaseUrl(baseUrl);
            endpoint = resolvedBaseUrl + "/chat-messages";
            URL url = new URL(endpoint);
            conn = (HttpURLConnection) url.openConnection();
            prepareConnection(conn);
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + appKey);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);
            // 建连超时保留：网络不通时必须快速失败，否则线程会被长时间占住
            conn.setConnectTimeout(5000);
            // 读超时 0 = 不设上限：大模型（尤其内网自建模型）生成耗时不可预估，
            // 平台不再按时间掐断，交互结束由前端主动中断（AbortController → 连接断开）触发
            conn.setReadTimeout(READ_TIMEOUT_MS);

            // 构建请求体
            String body = String.format(
                    "{\"inputs\":{},\"query\":\"%s\",\"response_mode\":\"streaming\",\"user\":\"cps-user\"}",
                    escapeJson(question)
            );

            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes("UTF-8"));
                os.flush();
            }

            // 获取输入流
            InputStream is = conn.getInputStream();
            reader = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            writer = response.getWriter();

            String line;
//            while ((line = reader.readLine()) != null) {
//                System.out.println("Dify原始行：["+line+"]");
//                writer.write(line+"\n");
//                writer.flush();
//            }
            while ((line = reader.readLine()) != null) {
                // Dify 的 SSE 格式为 data: {...}
                if (line.startsWith("data:")) {
                    String data = line.substring(5).trim();
                    if ("[DONE]".equals(data)) {
                        writer.write("data: [DONE]\n\n");
                        writer.flush();
                        break;
                    }
                    // 尝试解析 answer 字段
                    try {
                        com.alibaba.fastjson.JSONObject json = com.alibaba.fastjson.JSON.parseObject(data);
                        String answer = json.getString("answer");
                        if (answer != null) {
                            // 封装成前端期望的格式
                            com.alibaba.fastjson.JSONObject out = new com.alibaba.fastjson.JSONObject();
                            out.put("answer", answer);
                            writer.write("data: " + out.toJSONString() + "\n\n");
                            writer.flush();
                        }
                    } catch (Exception e) {
                        // 解析失败，原样转发（但前端只认 answer）
                        writer.write(line + "\n\n");
                        writer.flush();
                    }
                }
            }
        } catch (Exception e) {
            String msg = buildCallFailureMessage("流式调用 Dify 失败", endpoint, baseUrl, e);
            // 发送错误事件给前端
            if (writer != null) {
                writer.write("data: {\"error\":\"" + escapeJson(msg) + "\"}\n\n");
                writer.flush();
            }
            throw new RuntimeException(msg, e);
        } finally {
            if (reader != null) try { reader.close(); } catch (IOException ignored) {}
            if (conn != null) conn.disconnect();
        }
    }

    /**
     * 流式调用 Dify（支持多轮会话），逐段回调增量文本。
     *
     * <p>与 {@link #streamChat(String, String, String, HttpServletResponse)} 的区别：
     * 本方法<b>不直接写 HTTP 响应</b>，而是把增量交给调用方（由业务层决定如何推给前端、
     * 如何落库），并返回 Dify 的会话 ID —— 这是「个人交互历史 + 多轮上下文」的关键。</p>
     *
     * @param appKey             智能体绑定的 Dify 应用密钥
     * @param baseUrl            智能体绑定的 Dify 服务地址（为空回退全局配置）
     * @param question           用户提问
     * @param difyConversationId 上轮 Dify 会话 ID（首轮为空）
     * @param userId             调用人标识（Dify 侧 user 字段，便于其侧统计）
     * @param onChunk            增量回调（每收到一段 answer 调用一次，可为空）
     * @return 本次回答的完整文本 + 会话 ID
     */
    public DifyStreamResult streamChat(String appKey, String baseUrl, String question,
                                       String difyConversationId, String userId,
                                       java.util.function.Consumer<String> onChunk) {
        return streamChat(appKey, baseUrl, question, null, difyConversationId, userId, onChunk);
    }

    /**
     * 流式调用 Dify（带附件）。
     *
     * <p>附件先经 {@link #uploadFile} 上传到 Dify，这里只携带
     * {@code files[].upload_file_id}（transfer_method=local_file），
     * 由 Dify 侧关联到本次消息 —— 平台不保存文件内容。</p>
     *
     * @param attachments 本轮附件，可空；为空时与无附件版本完全一致
     */
    public DifyStreamResult streamChat(String appKey, String baseUrl, String question,
                                       List<AgentChatAttachment> attachments,
                                       String difyConversationId, String userId,
                                       java.util.function.Consumer<String> onChunk) {
        HttpURLConnection conn = null;
        BufferedReader reader = null;
        DifyStreamResult result = new DifyStreamResult();
        StringBuilder full = new StringBuilder();
        String endpoint = null;

        try {
            String resolvedBaseUrl = resolveBaseUrl(baseUrl);
            endpoint = resolvedBaseUrl + "/chat-messages";
            URL url = new URL(endpoint);
            conn = (HttpURLConnection) url.openConnection();
            prepareConnection(conn);
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + appKey);
            conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8");
            conn.setRequestProperty("Accept", "text/event-stream");
            conn.setDoOutput(true);
            // 建连超时保留：端口不可达时快速报错，便于定位网络策略问题
            conn.setConnectTimeout(5000);
            // 读超时 0 = 不设上限：首字延迟与长回答完全由 Dify/模型决定，
            // 平台不再按时间掐断；超长等待由用户在界面上「停止生成」中断
            conn.setReadTimeout(READ_TIMEOUT_MS);

            JSONObject payload = new JSONObject(true);
            payload.put("inputs", new JSONObject());
            payload.put("query", question == null ? "" : question);
            payload.put("response_mode", "streaming");
            payload.put("user", (userId == null || userId.trim().isEmpty()) ? "cps-user" : userId.trim());
            if (difyConversationId != null && !difyConversationId.trim().isEmpty()) {
                payload.put("conversation_id", difyConversationId.trim());
            }
            applyAttachments(payload, attachments);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload.toJSONString().getBytes("UTF-8"));
                os.flush();
            }

            int code = conn.getResponseCode();
            if (code != 200) {
                String err = readQuietly(conn.getErrorStream());
                throw new RuntimeException("Dify 返回错误码 " + code + (err.isEmpty() ? "" : "：" + err));
            }

            reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (!trimmed.startsWith("data:")) {
                    continue;
                }
                String data = trimmed.substring(5).trim();
                if (data.isEmpty()) {
                    continue;
                }
                if ("[DONE]".equals(data)) {
                    break;
                }
                JSONObject json;
                try {
                    json = JSON.parseObject(data);
                } catch (Exception ignore) {
                    // 非 JSON 的心跳/注释行，忽略
                    continue;
                }
                if (json == null) {
                    continue;
                }

                String cid = json.getString("conversation_id");
                if (cid != null && !cid.isEmpty()) {
                    result.setConversationId(cid);
                }
                String mid = json.getString("id");
                if (mid != null && !mid.isEmpty()) {
                    result.setMessageId(mid);
                }

                String event = json.getString("event");
                if ("error".equals(event)) {
                    throw new RuntimeException("Dify 返回错误：" + json.getString("message"));
                }
                String answer = json.getString("answer");
                if (answer != null && !answer.isEmpty()) {
                    full.append(answer);
                    if (onChunk != null) {
                        onChunk.accept(answer);
                    }
                }
                if ("message_end".equals(event)) {
                    break;
                }
            }

            result.setAnswer(full.toString());
            return result;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(buildCallFailureMessage("流式调用 Dify 失败", endpoint, baseUrl, e), e);
        } finally {
            if (reader != null) try { reader.close(); } catch (IOException ignored) {}
            if (conn != null) conn.disconnect();
        }
    }

    /** 安静地读完错误流（仅用于错误提示拼装，不影响主流程） */
    private String readQuietly(InputStream inputStream) {
        if (inputStream == null) {
            return "";
        }
        try {
            String text = readResponse(inputStream);
            return text.length() > 500 ? text.substring(0, 500) : text;
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * 流式调用结果：完整回答 + Dify 会话标识。
     *
     * <p>{@code conversationId} 由 Dify 在首个 message 事件中给出，
     * 业务层需回写会话表，下一轮追问才能带上上下文。</p>
     */
    public static class DifyStreamResult {

        /** Dify 会话 ID（多轮上下文用） */
        private String conversationId;

        /** Dify 消息 ID（排障用，可空） */
        private String messageId;

        /** 本次回答的完整文本 */
        private String answer;

        public String getConversationId() { return conversationId; }
        public void setConversationId(String conversationId) { this.conversationId = conversationId; }

        public String getMessageId() { return messageId; }
        public void setMessageId(String messageId) { this.messageId = messageId; }

        public String getAnswer() { return answer; }
        public void setAnswer(String answer) { this.answer = answer; }
    }

//    // 普通调用（拿最终结果）
//    public String chat(String question) {
//        HttpURLConnection conn = null;
//        BufferedReader br = null;
//        try {
//            URL url = new URL(DifyConfig.BASE_URL + "/chat-messages");
//            conn = (HttpURLConnection) url.openConnection();
//            conn.setRequestMethod("POST");
//            conn.setRequestProperty("Authorization", "Bearer " + DifyConfig.API_KEY);
//            conn.setRequestProperty("Content-Type", "application/json");
//            conn.setDoOutput(true);
//            conn.setConnectTimeout(5000);
//            conn.setReadTimeout(30000);
//
//            String body = String.format(
//                    "{\"inputs\":{},\"query\":\"%s\",\"response_mode\":\"blocking\",\"user\":\"cps-user\"}",
//                    escapeJson(question)
//            );
//
//            try (OutputStream os = conn.getOutputStream()) {
//                os.write(body.getBytes("UTF-8"));
//                os.flush();
//            }
//
//            br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
//            StringBuilder sb = new StringBuilder();
//            String line;
//            while ((line = br.readLine()) != null) {
//                sb.append(line);
//            }
//            return sb.toString();
//        } catch (Exception e) {
//            throw new RuntimeException("调用 Dify 失败", e);
//        } finally {
//            if (br != null) try { br.close(); } catch (IOException ignored) {}
//            if (conn != null) conn.disconnect();
//        }
//    }

    // 简单转义 JSON 字符串中的特殊字符
    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    // 解析 Dify 服务地址：智能体未单独配置时回退到全局默认
    private String resolveBaseUrl(String baseUrl) {
        String resolved;
        if (baseUrl != null && !baseUrl.trim().isEmpty()) {
            resolved = baseUrl.trim();
        } else {
            String fallback = DifyConfig.BASE_URL;
            if (fallback == null || fallback.trim().isEmpty()) {
                // 全局默认也是空的（已移除内置内网地址）：给出可定位的提示，而不是拼出非法 URL
                throw new IllegalStateException(
                        "该智能体未绑定 Dify 服务地址（DIFY_BASE_URL），且未配置全局默认 dify.base-url");
            }
            resolved = fallback.trim();
        }
        while (resolved.endsWith("/")) {
            resolved = resolved.substring(0, resolved.length() - 1);
        }
        if (!resolved.startsWith("http://") && !resolved.startsWith("https://")) {
            // 历史数据可能没写协议，补 http 而不是让 URL 构造直接失败
            resolved = "http://" + resolved;
        }
        return normalizeHostForRuntime(resolved);
    }

    /**
     * 按运行位置修正主机名，避免「Connection refused」：
     * <ul>
     *   <li>容器内：{@code localhost/127.0.0.1} 指向容器自身，Dify 实际在宿主机上 → 改走 host.docker.internal</li>
     *   <li>宿主机上：{@code host.docker.internal} 只在容器内可解析 → 改走 localhost</li>
     * </ul>
     *
     * <p>只替换主机名，端口与路径保持不变；发生改写时打 WARN，便于排查配置来源。</p>
     */
    private String normalizeHostForRuntime(String url) {
        if (url == null || url.isEmpty()) {
            return url;
        }
        String fixed = url;
        if (RUNNING_IN_DOCKER) {
            fixed = fixed.replace("//localhost", "//host.docker.internal")
                    .replace("//127.0.0.1", "//host.docker.internal");
        } else if (fixed.contains("host.docker.internal")) {
            fixed = fixed.replace("host.docker.internal", "localhost");
        }
        if (!fixed.equals(url)) {
            log.warn("Dify 地址按当前运行环境自动改写（避免连接被拒）：{} -> {}", url, fixed);
        }
        return fixed;
    }

    /**
     * Dify 连接的 TLS 预处理：仅当开启 {@code dify.tls.insecure} 且目标为 HTTPS 时放宽证书校验。
     *
     * <p>内网 Dify 常用自签名证书，默认校验会报 PKIX/SSLHandshakeException；
     * 该开关只作用于 Dify 调用，不影响系统其它 HTTPS 请求。</p>
     */
    private void prepareConnection(HttpURLConnection conn) {
        if (!(conn instanceof javax.net.ssl.HttpsURLConnection) || !TLS_INSECURE) {
            return;
        }
        try {
            javax.net.ssl.HttpsURLConnection https = (javax.net.ssl.HttpsURLConnection) conn;
            https.setSSLSocketFactory(insecureSocketFactory());
            https.setHostnameVerifier((host, session) -> true);
            log.warn("已按 dify.tls.insecure=true 跳过 Dify HTTPS 证书校验（仅限内网自签证书场景）");
        } catch (Exception e) {
            log.warn("配置 Dify TLS 跳过校验失败，将使用默认校验", e);
        }
    }

    /** 宽松信任所有证书的 SocketFactory（仅 Dify 调用使用） */
    private javax.net.ssl.SSLSocketFactory insecureSocketFactory() throws Exception {
        if (INSECURE_FACTORY == null) {
            synchronized (DifyService.class) {
                if (INSECURE_FACTORY == null) {
                    javax.net.ssl.SSLContext ctx = javax.net.ssl.SSLContext.getInstance("TLS");
                    ctx.init(null, new javax.net.ssl.TrustManager[]{new javax.net.ssl.X509TrustManager() {
                        public void checkClientTrusted(java.security.cert.X509Certificate[] chain, String authType) {
                            // 内网自签证书：不校验
                        }

                        public void checkServerTrusted(java.security.cert.X509Certificate[] chain, String authType) {
                            // 内网自签证书：不校验
                        }

                        public java.security.cert.X509Certificate[] getAcceptedIssuers() {
                            return new java.security.cert.X509Certificate[0];
                        }
                    }}, new java.security.SecureRandom());
                    INSECURE_FACTORY = ctx.getSocketFactory();
                }
            }
        }
        return INSECURE_FACTORY;
    }

    /** 地址里是否显式带了端口（用于「连接被拒」时提示补端口） */
    private boolean hasExplicitPort(String url) {
        try {
            return new java.net.URI(url).getPort() != -1;
        } catch (Exception e) {
            return true;
        }
    }

    /**
     * 调用失败时的可定位提示：带上实际请求的目标地址，并把常见的「连接被拒」翻译成可操作的建议。
     *
     * <p>只拼地址与异常原因，不含密钥。</p>
     */
    private String buildCallFailureMessage(String action, String endpoint, String rawBaseUrl, Exception e) {
        StringBuilder sb = new StringBuilder(action).append(": ").append(e.getMessage());
        if (endpoint != null) {
            sb.append("（目标地址：").append(endpoint).append("）");
        }
        log.warn("{}，endpoint={}，baseUrl={}，cause={}", action, endpoint, rawBaseUrl, e.toString());
        if (e instanceof java.net.ConnectException) {
            sb.append("；目标端口不可达：请确认该地址在服务器上可访问");
            if (!hasExplicitPort(endpoint)) {
                // 典型场景：Dify 监听 9527，但地址只写了 https://host/v1 → 实际连到 443
                sb.append("；当前地址未写端口，若 Dify 使用非标准端口，请写成 https://主机:9527/v1");
            }
        } else if (e instanceof java.net.UnknownHostException) {
            sb.append("；域名无法解析：请检查地址中的主机名");
        } else if (e instanceof java.net.SocketTimeoutException) {
            sb.append("；连接超时：请检查网络策略或 Dify 服务负载");
        }
        return sb.toString();
    }



    /**
     * 阻塞模式调用 Dify（按智能体绑定的 appKey/baseUrl），返回解析好的 answer 和 actions
     */
    public Map<String, Object> chatBlocking(String appKey, String baseUrl, String question) {
        return chatBlocking(appKey, baseUrl, question, null, null);
    }

    /**
     * 阻塞模式（可带 Dify 会话 ID，用于「流式失败后回退」保持多轮上下文）。
     *
     * @param difyConversationId 上一轮 Dify 会话 ID，可空
     * @param userId             用作 Dify 的 user 标识，可空
     */
    public Map<String, Object> chatBlocking(String appKey, String baseUrl, String question,
                                            String difyConversationId, String userId) {
        return chatBlocking(appKey, baseUrl, question, null, difyConversationId, userId);
    }

    /**
     * 阻塞模式（带附件）：流式不可用时的兜底，同样把附件交给 Dify。
     *
     * @param attachments 本轮附件，可空
     */
    public Map<String, Object> chatBlocking(String appKey, String baseUrl, String question,
                                            List<AgentChatAttachment> attachments,
                                            String difyConversationId, String userId) {
        HttpURLConnection conn = null;
        String endpoint = null;
        try {
            String resolvedBaseUrl = resolveBaseUrl(baseUrl);
            endpoint = resolvedBaseUrl + "/chat-messages";
            URL url = new URL(endpoint);
            conn = (HttpURLConnection) url.openConnection();
            prepareConnection(conn);
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + appKey);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);
            // 建连超时保留：端口不可达时快速报错
            conn.setConnectTimeout(5000);
            // 读超时 0 = 不设上限：阻塞模式要等模型把完整答案生成完，
            // 耗时由模型侧决定，平台不再设置时间上限
            conn.setReadTimeout(READ_TIMEOUT_MS);

            String requestBody = buildRequestBody(question, attachments, difyConversationId, userId);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(requestBody.getBytes("UTF-8"));
                os.flush();
            }

            int responseCode = conn.getResponseCode();
            if (responseCode != 200) {
                throw new RuntimeException("Dify 返回错误码: " + responseCode);
            }

            String jsonResponse = readResponse(conn.getInputStream());
            JSONObject result = JSON.parseObject(jsonResponse);
            String answer = result.getString("answer");

            // 准备返回数据
            Map<String, Object> finalResult = new HashMap<>();
            finalResult.put("answer", answer);
            finalResult.put("actions", new ArrayList<>());
            // 回传 Dify 会话/Messages ID：非流式兜底时用于续接多轮
            finalResult.put("conversationId", result.getString("conversation_id"));
            finalResult.put("messageId", result.getString("id"));

            // 如果 answer 是一个包含 answer 和 actions 的 JSON 字符串，则二次解析
            if (answer != null && answer.trim().startsWith("{")) {
                try {
                    JSONObject inner = JSON.parseObject(answer);
                    if (inner.containsKey("answer")) {
                        finalResult.put("answer", inner.getString("answer"));
                    }
                    if (inner.containsKey("actions")) {
                        JSONArray actions = inner.getJSONArray("actions");
                        finalResult.put("actions", actions);
                    }
                } catch (Exception e) {
                    // 解析失败，保持原样
                }
            }

            return finalResult;
        } catch (Exception e) {
            throw new RuntimeException(buildCallFailureMessage("阻塞调用 Dify 失败", endpoint, baseUrl, e), e);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private String buildRequestBody(String question, List<AgentChatAttachment> attachments,
                                    String difyConversationId, String userId) {
        JSONObject payload = new JSONObject(true);
        payload.put("inputs", new JSONObject());
        payload.put("query", question == null ? "" : question);
        payload.put("response_mode", "blocking");
        payload.put("user", (userId == null || userId.trim().isEmpty()) ? "cps-user" : userId.trim());
        if (difyConversationId != null && !difyConversationId.trim().isEmpty()) {
            payload.put("conversation_id", difyConversationId.trim());
        }
        applyAttachments(payload, attachments);
        return payload.toJSONString();
    }

    /**
     * 把附件写入请求体 {@code files} 数组（Dify chat-messages 的约定格式）。
     *
     * <p>格式：{@code [{type, transfer_method:"local_file", upload_file_id}]}，
     * 其中 type 按扩展名推断（image/audio/video/document），
     * 与 Dify 工作流里定义的变量类型对齐。</p>
     */
    private void applyAttachments(JSONObject payload, List<AgentChatAttachment> attachments) {
        if (attachments == null || attachments.isEmpty()) {
            return;
        }
        JSONArray files = new JSONArray();
        for (AgentChatAttachment item : attachments) {
            if (item == null || item.getUploadFileId() == null || item.getUploadFileId().trim().isEmpty()) {
                continue;
            }
            JSONObject file = new JSONObject(true);
            file.put("type", resolveDifyFileType(item.getFileName()));
            file.put("transfer_method", "local_file");
            file.put("upload_file_id", item.getUploadFileId().trim());
            files.add(file);
        }
        if (!files.isEmpty()) {
            payload.put("files", files);
        }
    }

    /** 按扩展名推断 Dify 附件类型（document / image / audio / video） */
    static String resolveDifyFileType(String fileName) {
        String ext = "";
        if (fileName != null) {
            int dot = fileName.lastIndexOf('.');
            if (dot >= 0 && dot < fileName.length() - 1) {
                ext = fileName.substring(dot + 1).toLowerCase();
            }
        }
        if ("png".equals(ext) || "jpg".equals(ext) || "jpeg".equals(ext) || "gif".equals(ext)
                || "webp".equals(ext) || "svg".equals(ext) || "bmp".equals(ext)) {
            return "image";
        }
        if ("mp3".equals(ext) || "m4a".equals(ext) || "wav".equals(ext)
                || "amr".equals(ext) || "mpga".equals(ext) || "ogg".equals(ext)) {
            return "audio";
        }
        if ("mp4".equals(ext) || "mov".equals(ext) || "mpeg".equals(ext) || "webm".equals(ext)) {
            return "video";
        }
        return "document";
    }

    /**
     * 上传附件到 Dify（{@code POST /files/upload}，multipart/form-data）。
     *
     * <p>平台只做即时中转，不落本地磁盘：Dify 返回的 file id 随后随提问提交，
     * 由 Dify 负责持久化与后续引用。</p>
     *
     * @return {uploadFileId, fileName, fileType, size}
     */
    public Map<String, Object> uploadFile(String appKey, String baseUrl, String fileName,
                                          String contentType, byte[] content, String userId) {
        HttpURLConnection conn = null;
        String endpoint = null;
        try {
            String resolvedBaseUrl = resolveBaseUrl(baseUrl);
            endpoint = resolvedBaseUrl + "/files/upload";
            URL url = new URL(endpoint);
            conn = (HttpURLConnection) url.openConnection();
            prepareConnection(conn);
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + appKey);
            String boundary = "----CpsAgentUpload" + System.currentTimeMillis();
            conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
            conn.setDoOutput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(UPLOAD_TIMEOUT_MS);

            byte[] body = buildMultipartBody(boundary, fileName, contentType, content, userId);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body);
                os.flush();
            }

            int code = conn.getResponseCode();
            if (code != 200 && code != 201) {
                String err = readQuietly(conn.getErrorStream());
                throw new RuntimeException("Dify 文件上传失败（HTTP " + code + "）"
                        + (err.isEmpty() ? "" : "：" + err));
            }

            String text = readResponse(conn.getInputStream());
            JSONObject json = JSON.parseObject(text);
            String fileId = json == null ? null : json.getString("id");
            if (fileId == null || fileId.trim().isEmpty()) {
                throw new RuntimeException("Dify 文件上传成功但未返回文件 ID：" + text);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("uploadFileId", fileId);
            result.put("fileName", json.getString("name") == null || json.getString("name").isEmpty()
                    ? fileName : json.getString("name"));
            result.put("fileType", resolveDifyFileType(fileName));
            result.put("size", json.getLongValue("size"));
            return result;
        } catch (Exception e) {
            throw new RuntimeException(buildCallFailureMessage("上传附件到 Dify 失败", endpoint, baseUrl, e), e);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** 构造上传附件的 multipart 请求体（user 字段 + file 文件段） */
    private byte[] buildMultipartBody(String boundary, String fileName, String contentType,
                                      byte[] content, String userId) throws IOException {
        String safeName = (fileName == null || fileName.trim().isEmpty()) ? "file" : fileName.trim();
        // 头部只允许行内字符：换行/引号必须清理，否则会破坏 Content-Disposition
        safeName = safeName.replace("\"", "_").replace("\r", " ").replace("\n", " ");
        String mime = (contentType == null || contentType.trim().isEmpty())
                ? "application/octet-stream" : contentType.trim();
        String user = (userId == null || userId.trim().isEmpty()) ? "cps-user" : userId.trim();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        // user 字段（Dify 必填）
        out.write(("--" + boundary + "\r\n").getBytes("UTF-8"));
        out.write("Content-Disposition: form-data; name=\"user\"\r\n\r\n".getBytes("UTF-8"));
        out.write(user.getBytes("UTF-8"));
        out.write("\r\n".getBytes("UTF-8"));
        // file 字段；文件名同时给出 filename*，保证中文名不乱码
        out.write(("--" + boundary + "\r\n").getBytes("UTF-8"));
        out.write(("Content-Disposition: form-data; name=\"file\"; filename=\"" + safeName + "\"; filename*=UTF-8''"
                + java.net.URLEncoder.encode(safeName, "UTF-8").replace("+", "%20") + "\r\n").getBytes("UTF-8"));
        out.write(("Content-Type: " + mime + "\r\n\r\n").getBytes("UTF-8"));
        if (content != null) {
            out.write(content);
        }
        out.write("\r\n".getBytes("UTF-8"));
        out.write(("--" + boundary + "--\r\n").getBytes("UTF-8"));
        return out.toByteArray();
    }

    private String readResponse(InputStream inputStream) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(inputStream, "UTF-8"))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }




}
