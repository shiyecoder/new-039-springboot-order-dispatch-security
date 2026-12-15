# 基于SpringBoot+Vue的代驾订单调度与司机安全管理系统

**项目编号** `NEW-039`  
**技术栈** Spring Boot / Vue / MySQL

需要源码、SQL 或配套资料，请通过[领取说明](https://github.com/shiyecoder/project-showcase/blob/main/GET-PROJECT.md)里的微信或抖音联系，发送「领取项目 NEW-039，基于SpringBoot+Vue的代驾订单调度与司机安全管理系统」。具体材料以回复为准。

## 项目简介

订单按距离派单，行程全程分享给紧急联系人，司机需通过背景审核与培训，异常停留与偏航自动预警，结束后自动计费与评价。

代驾是夜间高频、安全敏感的行业，司机背景、接单轨迹、行程分享缺一不可。客户喝多了说不清位置，司机找不到人，双方体验都差。

#### 适用角色

- **客户**　下单、查看司机位置、分享行程、评价。
- **管理员**　司机审核、培训、安全事件。

#### 核心功能

**派单与接单**

- **就近派单**　按直线距离与司机评分派。
- **手动调度**　无司机接单时调度介入。
- **身份码**　上车前核对，防止上错车。

**安全监控**

- **行程分享**　生成链接给紧急联系人。
- **偏航预警**　偏离路线 1 公里触发。
- **异常停留**　停留超 10 分钟触发。

- **背景审核**　驾驶证、无犯罪记录。

#### 业务流程与规则

**核心业务流程**

客户填写起点终点与车型，系统按距离派单。司机接单后导航前往，客户可实时查看位置。上车前核对身份码，行程开始并分享给紧急联系人。行程中偏航或异常停留超过 10 分钟触发预警。到达后按里程与时长计费，客户支付并评价。司机背景年审与培训记录归档。

**关键业务规则**

背景审核或培训未通过的司机不可接单。行程开始前必须核对身份码，未核对不可开始计费。偏离路线 1 公里或停留超 10 分钟自动生成安全事件。行程分享链接有效期至行程结束后 2 小时。

#### 系统设计

- **分层约定**　Controller 只做参数校验与协议转换，业务规则全部落在 Service，Mapper 只负责数据访问。跨表事务在 Service 层用 @Transactional 声明，禁止在 Controller 中开启事务。

#### 业务数据

- **代驾司机**　相关记录包括姓名、电话、驾驶证号、未审、通过、驳回、培训是否通过、是否在线、评分。
- **代驾订单**　相关记录包括订单号、客户、司机、起点、终点、车型、里程 km。
- **行程分享**　相关记录包括订单、联系人电话、分享令牌、最后位置。
- **行程轨迹**　相关记录包括订单、经度、纬度、时间、偏航、异常停留。
- **安全事件**　相关记录包括订单、偏航、异常停留、纠纷、事故、描述、处理人、处理结果、待处理、已处理。

#### 技术栈与数据关联

案例采用 Spring Boot、MyBatis-Plus、Vue 3、Element Plus 和 MySQL。前端按角色提供操作页面、详情和查询入口，后端集中处理数据校验和业务状态，数据库保存流程各阶段产生的记录。阅读项目时可以先用代驾司机、代驾订单、行程分享定位核心数据，再对照页面操作前后的记录变化。查看业务页面时，可以把当前状态、提交人和处理结果放在一起核对。同一条记录从办理页面进入汇总查询之后，可以继续按对应业务条件回查详情，便于解释统计结果来自哪些操作。

## 界面截图

[![项目界面 1](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/01.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/01.jpg)
[![项目界面 2](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/02.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/02.jpg)

[![项目界面 3](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/03.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/03.jpg)
[![项目界面 4](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/04.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/04.jpg)

[![项目界面 5](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/05.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/05.jpg)
[![项目界面 6](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/06.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/06.jpg)

[![项目界面 7](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/07.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/07.jpg)
[![项目界面 8](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/08.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/08.jpg)

[![项目界面 9](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/09.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/09.jpg)
[![项目界面 10](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/10.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-039/10.jpg)

### 功能要点

- 派单与接单

- 安全监控

- 司机管理

### 演示视频

原项目包含演示视频。联系时发送「领取项目 NEW-039」，可一并询问对应视频。

[返回项目总目录](https://github.com/shiyecoder/project-showcase)
