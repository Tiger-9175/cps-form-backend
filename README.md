# cps-form-backend

CPS-FORM 平台群的**后端代码与增量 SQL 镜像仓库**：按平台拆分目录，源码抽取自宿主工程 `cps-form` 的
`cps-form-pub` / `cps-form-service` 模块，路径与宿主一致，可直接落回对应模块。

> 配套前端仓库：[cps-form-frontend](https://github.com/Tiger-9175/cps-form-frontend)

## 六个平台

| 目录 | 平台 | 后端包 | 模块 | 文件数 |
|---|---|---|---|---|
| `01-数据治理平台/` | 数据治理（元数据、标准、质量、血缘、资产目录、主数据 MDM） | `avicit.form.datagovernance` | pub + service | 885 |
| `02-成果共享平台/` | 成果共享（查询、字段配置、驾驶舱、同步、开放接口） | `avicit.form.resultshare` | pub + service | 160 |
| `03-智能体市场/` | 智能体中心（市场、对话、Dify 对接、用量看板） | `avicit.form.agentmarket` | pub + service | 42 |
| `04-ChatBI/` | 智能问数·旧版 | `avicit.form.chatbi` + `avicit.form.dataqa` | pub + service + test | 184 |
| `05-智能问数Next/` | 智能问数 Next（语义层 + 受控 NL2SQL） | `avicit.form.chatbinext` | 仅 service | 35 |
| `06-数据标注平台/` | 数据标注（模板、数据集、任务、标注、质检、结算） | `avicit.form.annotation` | pub + service | 66 |

## 目录结构

```text
<平台>/
├── cps-form-pub/src/main/java/avicit/form/<pkg>/        DTO / Entity
├── cps-form-service/src/main/java/avicit/form/<pkg>/    DAO / Service / Controller / Mapper XML
├── cps-form-service/src/test/java/avicit/form/<pkg>/   单元测试（仅 04 的 chatbi / dataqa 有）
└── db/                                                 该平台增量 SQL（含 可选-* 目录）
```

约定：

- **Mapper XML 与 DAO 同包同目录**（`dao/XxxMapper.xml`），不需要另拷 `resources/mapper`；
- 04 的 `cps-form-pub` 下含两个包：`chatbi` 与 **`dataqa`**（查询计划引擎，被 `ChatBiPlanCompiler` 等 3 个类强依赖）；
- 05 只在 `cps-form-service` 下有包 **`chatbinext`**（REST 前缀 `/api/chatbi-next`，随主应用 :11004 启动，数据源 `@DS("lcqd")`）；
- 06 的 `dao` 下是 8 个 DAO + 8 个 `*Mapper.xml`。

## 技术栈

- Java 8 + Spring Boot 2.7，MyBatis（XML 映射），Oracle（schema `LCQD`），
  `dynamic-datasource`（`@DS("lcqd")`），Redis
- 对外能力：SSE 流式（智能体对话、旧版问数）、Dify 应用对接（对话/附件上传）、
  受控 NL2SQL（白名单 + 只读校验 + 自动修复）
- 门户菜单数据在 `CPS5ALL.APP_MENU`，脚本中相关部分需以 **CPS5ALL** 执行

## 说明

- 仅含六平台业务代码与增量 SQL，**不含**宿主框架（`avicit platform6`、`cps-form-boot` 配置、公共 starter），
  **不能独立编译**，需完整 `cps-form` 构建环境。
- SQL 命名：`V1.0_xxx`（问数/成果）、`V5.x_xxx`（治理/智能体），按版本号顺序执行；
  `可选-*` 目录为按需执行的数据修正 / 演示 / 核对脚本。
- 各平台的身份鉴权、开关与超时均有代码默认值，可用启动参数或环境变量覆盖，详见交付包内各平台 README。

## 更新方式

改动仍在宿主工程 `cps-form` 中提交，随后按相同路径镜像同步到本仓库对应平台目录（含 `db/`）。
