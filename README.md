# 🗺️ 自然语言到地图标注系统

一个将自然语言描述转换为地图标注的完整Demo系统。

## 技术栈

- **后端**: Java 17 + Spring Boot 3.2 + MyBatis Plus + PostGIS
- **前端**: Vue 3 + Vite + Leaflet
- **数据库**: PostgreSQL + PostGIS

## 功能特性

- ✅ 自然语言解析（支持中文地址和类型识别）
- ✅ 地理编码（地址 → 经纬度）
- ✅ 地图标注（Leaflet交互式地图）
- ✅ CRUD操作（增删改查标注）
- ✅ 空间查询（附近搜索）

## 快速启动

### 1. 环境要求

- JDK 17+
- Node.js 18+
- PostgreSQL 12+ with PostGIS extension

### 2. 数据库设置

```bash
# 1. 创建数据库
psql -U postgres -c "CREATE DATABASE nlmap;"

# 2. 连接数据库并执行初始化脚本
psql -U postgres -d nlmap -f database/init.sql
```

### 3. 后端启动

```bash
cd backend

# 修改配置文件中的数据库连接信息
# 编辑 src/main/resources/application.yml

# 启动后端服务
./mvnw spring-boot:run
# 或
mvn spring-boot:run
```

后端服务将运行在 `http://localhost:8080`

### 4. 前端启动

```bash
cd frontend

# 安装依赖
npm install

# 启动开发服务器
npm run dev
```

前端服务将运行在 `http://localhost:3000`

### 5. 访问系统

打开浏览器访问 `http://localhost:3000`

## 使用示例

在输入框中输入以下自然语言描述：

```
北京市朝阳区三里屯附近的餐厅
```

系统会自动：
1. 解析出地点：`北京朝阳区三里屯`
2. 识别类型：`餐厅`
3. 地理编码获取坐标
4. 在地图上添加标注 🍽️

## API 接口

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/markers/nl | 自然语言添加标注 |
| GET | /api/markers | 获取所有标注 |
| GET | /api/markers/{id} | 获取指定标注 |
| POST | /api/markers | 直接添加标注 |
| DELETE | /api/markers/{id} | 删除标注 |
| GET | /api/markers/nearby | 附近搜索 |
| POST | /api/markers/parse | NLP解析测试 |

## 项目结构

```
nl-map-demo/
├── backend/                    # 后端 Spring Boot 项目
│   ├── src/main/java/com/demo/nlmap/
│   │   ├── NlMapApplication.java
│   │   ├── entity/             # 实体类
│   │   ├── mapper/             # MyBatis Mapper
│   │   ├── service/            # 业务逻辑
│   │   └── controller/         # REST API
│   └── src/main/resources/
│       └── application.yml     # 配置文件
├── frontend/                   # 前端 Vue 项目
│   ├── src/
│   │   ├── App.vue            # 主组件
│   │   └── main.js
│   ├── index.html
│   └── package.json
└── database/
    └── init.sql               # 数据库初始化脚本
```

## NLP解析支持的输入格式

- `北京市朝阳区三里屯附近的餐厅`
- `上海陆家嘴附近的酒店`
- `杭州西湖附近2公里内的公园`
- `深圳南山附近的学校`

## 技术亮点

1. **NLP解析**: 规则引擎 + 关键词映射，支持地点、类型、半径提取
2. **地理编码**: Nominatim (OpenStreetMap) 免费API + 预设坐标缓存
3. **空间索引**: PostGIS GIST索引，毫秒级空间查询
4. **前后端分离**: RESTful API + Vue3 Composition API

## License

MIT License
