# ChatBI Next

智能问数 Next（cps-cn）：语义层 + 受控 NL2SQL + SQL 校验/执行。

本包已并入 `cps-form-service`，与 `avicit.form.datagovernance` 同级，不再提供独立启动类和独立 jar；
运行时随 `cps-form-boot` 主应用一起启动（端口 11004），数据源走宿主的 `@DS("lcqd")`。

> **Bean 命名约束**：宿主会加载平台 starter，`SqlExecutionService` 等通用类名已存在同名 Bean。
> 本包所有 Spring 组件必须显式指定 `chatBiNext*` 前缀的 Bean 名，否则启动报
> `ConflictingBeanDefinitionException`。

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
mvn -s ..\..\settings-local.xml -pl cps-form-boot -am package -DskipTests
java -jar cps-form-boot\target\cps-form-boot.jar --spring.profiles.active=local
```

数据库连接由宿主 `spring.datasource.dynamic.datasource.lcqd` 提供，不再单独配置：
`jdbc:oracle:thin:@//127.0.0.1:1521/XEPDB1`，`LCQD / LCQD`。

## 配置

按内网规范，本模块**不向 `cps-form-service` / `cps-form-boot` 的 `resources` 目录新增或修改任何文件**。
所有配置项都有代码默认值，按需通过环境变量或启动参数覆盖，无需改 yml：

```text
chatbi-next.max-rows                   默认 50
chatbi-next.query-timeout-seconds      默认 20
chatbi-next.schema                     默认 LCQD
chatbi-next.semantic-store             默认 ./data/semantic-model.json
chatbi-next.auth.token-secret          默认 chatbi-next-local-secret（生产必须覆盖）
chatbi-next.auth.token-ttl-seconds     默认 300
chatbi-next.auth.allow-legacy-header   默认 true
chatbi-next.llm.*                      LlmProperties 内置默认值
```

冷启动兜底文件放在运行目录 `data/semantic-model.json`（当前 `后端/cps-form/data/semantic-model.json` 已存在）；
缺失时以空模型启动，不影响宿主；数据库可用时优先读 `LCQD.CHATBI_NEXT_SEM_*`。

可通过环境变量覆盖：

```text
CHATBI_NEXT_TOKEN_SECRET
CHATBI_NEXT_TOKEN_TTL_SECONDS
CHATBI_NEXT_ALLOW_LEGACY_HEADER
CHATBI_NEXT_SEMANTIC_STORE
CHATBI_NEXT_LLM_ENABLED
CHATBI_NEXT_LLM_BASE_URL
CHATBI_NEXT_LLM_MODEL
CHATBI_NEXT_LLM_API_KEY
CHATBI_NEXT_LLM_LOAD_LEGACY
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
/api/chatbi-next → cps-form 宿主（本地 http://127.0.0.1:11004）
```

已并入宿主进程，网关无需再单独转发 11005。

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

随宿主 `cps-form-boot` 启动，health 检查：

```text
GET http://127.0.0.1:11004/api/chatbi-next/health
```

所有模块同时报 500 时，先查：

```powershell
Get-NetTCPConnection -State Listen -LocalPort 11004
```

没有监听说明宿主服务未启动，门户代理会返回 500，而不是各模块代码错误。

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
- 语义模型管理已并入门户（数据集 / 关系管理 / 版本发布 / 字段审计）；
- 已有 API Token（HMAC）与兼容头两种鉴权，尚无角色级权限；
- 已有 100 条独立 GT Benchmark，列别名在结果比对中归一化。
