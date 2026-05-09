# SkillShare 技能共享平台

> 基于 Spring Boot + Redis 的高并发技能分享/知识付费后端（学员端内容平台）

## 🎯 项目简介

SkillShare 是一个技能分享与知识付费平台后端，面向「学员端」的核心链路：课程发现 -> 下单（普通/秒杀）-> 钱包支付 -> 内容解锁（防盗版）-> 取消/退款 -> 评价 -> 推荐/社区。

## 🚀 技术栈

| 技术 | 版本 | 用途 |
|-----|------|------|
| Spring Boot | 2.3.x | 核心框架 |
| MyBatis-Plus | 3.4.x | ORM框架 |
| Redis | 6.x | 缓存、Lua、Stream、GEO、ZSet |
| Redisson | 3.13.x | 分布式锁 |
| MySQL | 8.x | 数据存储 |
| Knife4j (Swagger2) | 3.0.3 | API 文档/调试 |
| JWT | - | 本项目未接入 |
| Hutool | 5.8.x | 工具类库 |

## 📁 项目结构

```
hm-dianping/                  # Spring Boot 模块
├── src/main/java/com/skillshare/
│   ├── config/          # 配置类
│   ├── controller/      # 控制器层
│   ├── dto/             # 数据传输对象
│   ├── entity/          # 实体类
│   ├── exception/       # 异常处理
│   ├── interceptor/     # 拦截器
│   ├── job/             # 定时任务
│   ├── mapper/          # 数据访问层
│   ├── service/         # 业务逻辑层
│   │   └── impl/        # 实现类
│   └── utils/           # 工具类
├── src/main/resources/
│   ├── db/              # 数据库脚本
│   ├── mapper/          # MyBatis映射文件
│   └── application.yaml # 应用配置
└── pom.xml                    # Maven 配置
```

## ⭐ 核心功能

### 1. 高并发秒杀系统
- **Redis + Lua** 脚本实现库存预扣
- **Redis Stream** 异步处理下单请求（消费者落库）
- **幂等 + pending 恢复**：支持 pending list 处理与 XCLAIM 抢回卡住消息
- **一人一单**：Lua 侧拦截 + 订单侧幂等兜底
- **限流保护**：Redis Lua 滑动窗口限流（普通 100/min、秒杀 10/min）

### 2. 智能导师推荐
- **多维度评分模型**：评分(40%) + 订单数(30%) + 好评率(30%)
- **地理位置搜索**：基于 Redis GEO 实现附近导师搜索
- **智能排序**：距离+评分混合排序算法

### 3. 课程预约系统
- **分布式锁**：Redisson 保证时段并发安全
- **幂等性控制**：防止重复预约
- **上课提醒**：定时任务推送课程提醒

### 4. 钱包系统
- **充值/消费/收入/提现/退款** 全流程
- **分布式锁** 保证账户余额线程安全
- **交易流水** 完整记录可追溯

### 5. 学习社区
- **Feed流推送**：基于 Redis ZSet 实现关注流
- **点赞系统**：Sorted Set 实现点赞排序
- **学习心得分享**：发布心得/评论（绑定课程时会做已购校验）

### 6. 内容解锁（模拟防盗版）
- 课程公开详情不返回付费内容
- 付费内容接口需要登录且已购（tb_user_course）

### 7. 订单状态流转闭环
- 普通下单/秒杀下单 -> 支付 -> 取消未支付 / 退款已支付（秒杀单会恢复 Redis+DB 库存并回滚一人一单集合）
- 我的订单/订单详情/状态概览：调试不需要进 DB

## 🔧 快速开始

### 1. 环境准备
- JDK 1.8+
- Maven 3.6+
- MySQL 8.0+
- Redis 6.0+

### 2. 数据库初始化
```bash
# 进入模块目录
cd hm-dianping

# 创建数据库（建议 utf8mb4）
create database skillshare character set utf8mb4;

# 执行初始化脚本（主表结构/基础数据）
mysql -u root -p skillshare < src/main/resources/db/skillshare.sql

# 增量脚本：已购权益（内容鉴权）
mysql -u root -p skillshare < src/main/resources/db/skillshare_user_course.sql

# 增量脚本：课程评价（推荐/导师评分依赖）
mysql -u root -p skillshare < src/main/resources/db/skillshare_course_review.sql
```

### 3. 配置文件
修改 `hm-dianping/src/main/resources/application.yaml`，至少确认数据源与 Redis 配置：
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/skillshare?useSSL=false&serverTimezone=UTC
    username: your_username
    password: your_password
  redis:
    host: localhost
    port: 6379
    password: your_password
```

### 4. 启动项目
```bash
cd hm-dianping
mvn spring-boot:run
```

启动后打开 Knife4j：`http://127.0.0.1:8081/doc.html`

## 📚 API 文档

### 用户模块
| 接口 | 方法 | 描述 |
|-----|------|------|
| /user/code | POST | 发送验证码 |
| /user/login | POST | 用户登录 |
| /user/me | GET | 获取当前用户 |

### 导师模块
| 接口 | 方法 | 描述 |
|-----|------|------|
| /talent/of/type | GET | 按分类查询导师 |
| /talent/of/name | GET | 按名称搜索导师 |
| /talent/recommend | GET | 推荐导师（坐标 + 综合排序） |

### 课程模块
| 接口 | 方法 | 描述 |
|-----|------|------|
| /course/list/{talentId} | GET | 查询导师课程 |
| /course | POST | 新增课程 |
| /course/flash | POST | 新增限时特惠课程 |
| /course/search | GET | 课程搜索/筛选（学员端） |
| /course/flash/list | GET | 秒杀活动列表（学员端） |
| /course/{courseId} | GET | 课程公开详情（不返回付费内容） |
| /course/{courseId}/content | GET | 付费内容（需登录且已购） |
| /course/my | GET | 我的已购课程 |

### 订单模块
| 接口 | 方法 | 描述 |
|-----|------|------|
| /course-order/flash/{courseId} | POST | 限时特惠课程下单 |
| /course-order/buy/{courseId} | POST | 普通课程下单 |
| /course-order/pay/{orderId} | POST | 支付订单（payType=1 余额支付） |
| /course-order/cancel/{orderId} | POST | 取消未支付订单 |
| /course-order/refund/{orderId} | POST | 退款已支付订单 |
| /course-order/my | GET | 我的订单（支持 status 过滤） |
| /course-order/{orderId} | GET | 订单详情 |
| /course-order/my/overview | GET | 订单状态概览 |

### 预约模块
| 接口 | 方法 | 描述 |
|-----|------|------|
| /lesson-booking | POST | 创建预约（需订单已支付） |
| /lesson-booking/{id}/redeem | POST | 核销预约 |
| /lesson-booking/my | GET | 我的预约列表 |

### 评价模块
| 接口 | 方法 | 描述 |
|-----|------|------|
| /course-review | POST | 发表课程评价 |
| /course-review/of/course/{courseId} | GET | 课程评价列表（公开） |

### 钱包模块
| 接口 | 方法 | 描述 |
|-----|------|------|
| /wallet/balance | GET | 查询余额 |
| /wallet/recharge | POST | 充值 |
| /wallet/withdraw | POST | 提现 |
| /transaction/list | GET | 交易流水 |

### 社区模块
| 接口 | 方法 | 描述 |
|-----|------|------|
| /showcase/hot | GET | 热门学习心得 |
| /showcase | POST | 发布学习心得 |
| /showcase/like/{id} | PUT | 点赞 |
| /showcase/of/follow | GET | 关注流 |

### 评论模块
| 接口 | 方法 | 描述 |
|-----|------|------|
| /showcase-comments | POST | 发布评论 |
| /showcase-comments/of/showcase/{showcaseId} | GET | 获取评论列表 |

## 🔐 安全设计

### 1. 登录认证
- 基于 Token 的无状态认证
- Redis 存储登录状态，支持多端登录
- Token 自动续期机制
- 请求头：`Authorization: Bearer <token>`（或直接 `Authorization: <token>`）

### 2. 接口限流
- 基于 Redis Lua 的滑动窗口限流（原子化判定）
- 普通接口：100次/分钟
- 秒杀接口：10次/分钟

### 3. 数据安全
- 敏感操作使用分布式锁
- 幂等性控制防止重复提交
- 事务保证数据一致性

## ⚡ 性能优化

### 1. 缓存策略
- 热点数据 Redis 缓存
- 缓存穿透、击穿、雪崩防护
- 缓存与数据库双写一致性

### 2. 异步处理
- Redis Stream 异步处理订单
- 定时任务批量处理

### 3. 数据库优化
- 索引优化
- 分页查询
- 批量操作

## 📝 项目亮点

1. **高并发秒杀**：Lua 预扣库存 + Redis Stream 异步落库 + 幂等与 pending 恢复
2. **智能推荐/附近**：Redis GEO 附近检索 + 评价/订单等指标综合排序
3. **分布式能力**：Redisson 分布式锁 + Redis Lua 滑动窗口限流（原子化判定）
4. **完整业务闭环**：下单（普通/秒杀）-> 支付 -> 取消/退款 -> 内容鉴权 -> 评价/推荐
5. **代码规范**：统一异常处理、接口限流、日志记录

## 📄 许可证

[MIT License](LICENSE)

## 🤝 贡献

欢迎提交 Issue 和 Pull Request！

## 📧 联系

如有问题，请联系：your-email@example.com

---

> 本项目基于黑马点评项目改造，仅供学习交流使用
