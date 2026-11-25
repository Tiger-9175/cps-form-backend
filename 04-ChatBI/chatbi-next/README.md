# ChatBI Next

独立智能问数服务：语义层 + 受控 NL2SQL + SQL 校验/执行。

## 技术栈

```text
Java 8
Spring Boot 2.7.14
Spring JDBC
Oracle
```

## 本地运行

```powershell
cd E:\CPS_FORM\后端\cps-form
mvn -s ..\..\settings-local.xml -pl chatbi-next -am package -DskipTests
java -jar chatbi-next\target\chatbi-next-0.0.1-SNAPSHOTS.jar --server.port=11005
```

默认连接：

```text
jdbc:oracle:thin:@//127.0.0.1:1521/XEPDB1
LCQD / LCQD
```

可通过环境变量覆盖：

```text
CHATBI_NEXT_PORT
CHATBI_NEXT_DB_URL
CHATBI_NEXT_DB_USER
CHATBI_NEXT_DB_PASSWORD
CHATBI_NEXT_LLM_ENABLED
CHATBI_NEXT_LLM_BASE_URL
CHATBI_NEXT_LLM_MODEL
CHATBI_NEXT_LLM_API_KEY
```

## 试点数据集

```text
数据治理：
 dg_object        DG_BUSINESS_OBJECT
 dg_domain        DG_BUSINESS_DOMAIN
 dg_model         DG_DM_MODEL
 dg_logical_table DG_DM_LOGICAL_TABLE
 dg_logical_field DG_DM_LOGICAL_FIELD

成果共享：
 rs_record        RS_RECORD
 rs_category      RS_CATEGORY
 rs_sync          RS_SYNC_LOG
 rs_field_value   RS_FIELD_VALUE
 rs_stat          RS_STAT_SNAPSHOT
```

语义模型：

```text
src/main/resources/semantic-model.json
```

## 接口

```text
GET  /api/chatbi-next/health
GET  /api/chatbi-next/semantic/datasets
GET  /api/chatbi-next/semantic/datasets/{code}
POST /api/chatbi-next/semantic/datasets
PUT  /api/chatbi-next/semantic/datasets/{code}
DELETE /api/chatbi-next/semantic/datasets/{code}
GET  /api/chatbi-next/semantic/relations
POST /api/chatbi-next/semantic/relations
PUT  /api/chatbi-next/semantic/relations/{id}
DELETE /api/chatbi-next/semantic/relations/{id}
GET  /api/chatbi-next/semantic/schema/tables
GET  /api/chatbi-next/semantic/schema/columns
POST /api/chatbi-next/ask
POST /api/chatbi-next/sql/validate
POST /api/chatbi-next/sql/repair
POST /api/chatbi-next/benchmark/compare
```

多轮请求：

```json
{"question":"按分类呢","engine":"auto","sessionId":"demo"}
```

支持确定性追问：

```text
按业务域呢
按分类呢
只看已发布
只看草稿
```

示例：

```json
{"question":"按业务域统计业务对象数量"}
```

```json
{"sql":"SELECT COUNT(*) FROM LCQD.RS_RECORD"}
```

## 前端

独立前端入口：

```text
apps/avic-form/src/project/pages/avicit/form/chatbi-next/
```

菜单：

```text
智能问数 Next
  /nextchat        智能问答
  /nextdatasets    语义数据集
  /nextbenchmark   评测中心
  /nextdiagnostics SQL 诊断
```

开发代理：

```text
/api/chatbi-next → http://127.0.0.1:11005
```

生产网关必须按同路径转发。

## 语义数据集管理

前端 `NextDatasetsPage` 支持查看详情、新增、编辑、删除，以及：

```text
关系管理页签
从物理表探测字段
```

运行时主存储：

```text
CHATBI_NEXT_SEM_DATASET
CHATBI_NEXT_SEM_COLUMN
CHATBI_NEXT_SEM_RELATION
```

旧 `CHATBI_NEXT_SEMANTIC_MODEL` CLOB 保留为兼容快照；外部 `data/semantic-model.json` 仅作启动兜底。

版本/审批：

```text
GET  /semantic/versions
GET  /semantic/versions/{id}/diff
POST /semantic/versions/submit
POST /semantic/versions/{id}/approve
POST /semantic/versions/{id}/publish
POST /semantic/versions/{id}/rollback
```

草稿：

```text
管理端读写 WORKSPACE=DRAFT
问数链路只读 WORKSPACE=PUBLISHED
```

关系编辑：

```text
PUT /semantic/relations/{id}
```

关系新增/编辑会做：

```text
有向图环检测
字段类型族兼容
基数声明 + 真实 JOIN 数据分布校验
```

## API 鉴权

优先级：

```text
X-Chatbi-Token（HMAC-SHA256，网关签发）
→ 无 Token 且 allow-legacy-header=true 时兼容 X-User-Id
```

Token：

```text
base64url(userId|timestamp|nonce|roles) + "." + base64url(hmac)
```

配置：

```yaml
chatbi-next.auth.token-secret
chatbi-next.auth.token-ttl-seconds
chatbi-next.auth.allow-legacy-header
```

生产应关闭 legacy header。

操作审计：

```text
CHATBI_NEXT_AUDIT_LOG      请求级
CHATBI_NEXT_AUDIT_FIELD    字段级
```

查询：

```text
GET /api/chatbi-next/audit/fields?limit=100
```

前端语义数据集页签：

```text
数据集 / 关系管理 / 版本发布 / 字段审计
```

版本流程：

```text
提交审批 → 审批通过 → 发布
```

物理元数据探测：

```text
GET /semantic/schema/tables
GET /semantic/schema/columns
```

只读查询 `ALL_TABLES / ALL_TAB_COLUMNS`，保存数据集时校验表和字段真实存在。

## 启动与排障

优先使用幂等启动脚本：

```powershell
powershell -ExecutionPolicy Bypass -File .\start.ps1
```

脚本会先检查 health，已启动则直接返回；未启动才拉起 jar。

所有模块同时报 500 时，先查：

```powershell
Get-NetTCPConnection -State Listen -LocalPort 11005
```

没有监听说明服务未启动，门户代理会返回 500，而不是各模块代码错误。

## 当前定位

```text
试点域语义层
+ 规则 SQL 生成
+ LLM SQL 生成（本地复用旧 CHATBI_SETTING，生产用环境变量）
+ SQL Guard
+ 安全修复
+ JDBC 执行
```

LLM 生成的 SQL 仍必须通过表白名单和只读校验。

## Benchmark

```text
规则一致性：python delivery/qa/chatbi_next_benchmark_100.py
独立 ground truth：python delivery/qa/chatbi_next_ground_truth.py
GT 门禁：powershell delivery/qa/chatbi_next_gt_gate.ps1
新老双跑：python delivery/qa/chatbi_next_dual_run.py
```

独立 ground truth 的期望结果来自直接 SQL 快照，不再使用规则生成器作为答案。  
当前 100 个独立问题；`--expand` 可用于问法变体扩展；列别名在结果比对中归一化。

## 当前边界

- 只覆盖 10 个试点数据集；
- 规则生成器只覆盖计数/分组/列表/部分状态过滤；
- LLM 生成尚未做多轮 SQL 修复；
- 没有语义模型管理页；
- 没有认证/权限；
- 已有 15 条试点 Benchmark，但未做结果集级比对。
