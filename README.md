# cps-form-backend

CPS-FORM 四平台**后端代码**（按平台分目录），由宿主工程 `cps-form` 的 `cps-form-pub` / `cps-form-service` 模块按平台抽取而成。

## 目录

| 目录 | 平台 | 后端包名 | 模块 |
|---|---|---|---|
| `01-数据治理平台/` | 数据治理平台 | `avicit.form.datagovernance` | pub + service |
| `02-成果共享平台/` | 成果共享平台 | `avicit.form.resultshare` | pub + service |
| `03-智能体市场/` | 智能体市场 | `avicit.form.agentmarket` | pub + service |
| `04-ChatBI/` | ChatBI 智能问数平台 | `avicit.form.chatbi`、`avicit.form.dataqa` | pub + service（含单元测试） |

每个平台目录下：

```
<平台>/
├── cps-form-pub/src/main/java/avicit/form/<pkg>/        DTO / Entity
├── cps-form-service/src/main/java/avicit/form/<pkg>/    DAO / Service / Controller / Mapper XML
├── cps-form-service/src/test/java/avicit/form/<pkg>/   单元测试（仅 ChatBI / dataqa 有）
└── db/                                                 该平台增量 SQL 脚本
```

## 说明

- 代码路径与宿主工程一致，可直接复制回 `cps-form` 对应模块路径下使用。
- 本仓库仅为四平台业务代码，**不含**宿主框架（`avicit platform6`、`cps-form-boot` 配置、公共 starter），因此不能独立编译，需要具备完整宿主工程的构建环境。
- 数据库脚本为增量版本（V1.0_xxx / V5.x / V6.x 命名），按版本号顺序执行；`可选-*` 目录为按需执行的数据修正/核对脚本。

## 更新方式

改动仍在宿主工程 `cps-form` 中提交，随后按相同路径同步到本仓库对应平台目录。
