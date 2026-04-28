-- =====================================================
-- 自然语言地图标注系统 - PostgreSQL 数据库初始化脚本
-- 需要PostgreSQL 12+ 和 PostGIS扩展
-- =====================================================

-- 1. 创建数据库 (在postgres数据库中执行)
-- CREATE DATABASE nlmap;

-- 2. 连接到nlmap数据库后，执行以下脚本

-- 启用PostGIS扩展
CREATE EXTENSION IF NOT EXISTS postgis;
CREATE EXTENSION IF NOT EXISTS postgis_topology;

-- 3. 创建地图标注表
CREATE TABLE IF NOT EXISTS map_markers (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL COMMENT '标注名称',
    type VARCHAR(50) NOT NULL DEFAULT 'other' COMMENT '标注类型: restaurant, hotel, hospital, school, park, shop, other',
    description TEXT COMMENT '详细描述',
    location GEOMETRY(POINT, 4326) NOT NULL COMMENT '地理坐标点(PostGIS Point)',
    latitude DOUBLE PRECISION NOT NULL COMMENT '纬度',
    longitude DOUBLE PRECISION NOT NULL COMMENT '经度',
    address VARCHAR(500) COMMENT '地址',
    city VARCHAR(100) COMMENT '所属城市',
    raw_input TEXT COMMENT '原始自然语言输入',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 4. 创建空间索引 (大大提高空间查询性能)
CREATE INDEX IF NOT EXISTS idx_map_markers_location
ON map_markers USING GIST (location);

-- 5. 创建其他索引
CREATE INDEX IF NOT EXISTS idx_map_markers_type ON map_markers(type);
CREATE INDEX IF NOT EXISTS idx_map_markers_city ON map_markers(city);

-- 6. 添加注释
COMMENT ON TABLE map_markers IS '地图标注表';
COMMENT ON COLUMN map_markers.location IS '地理坐标点(WGS84坐标系)';
COMMENT ON COLUMN map_markers.type IS '标注类型枚举值: restaurant, hotel, hospital, school, park, shop, other';
COMMENT ON COLUMN map_markers.raw_input IS '用户输入的原始自然语言描述';

-- 7. 创建自动更新update_time的触发器函数
CREATE OR REPLACE FUNCTION update_modified_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.update_time = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

-- 8. 创建触发器
DROP TRIGGER IF EXISTS update_map_markers_modtime ON map_markers;
CREATE TRIGGER update_map_markers_modtime
    BEFORE UPDATE ON map_markers
    FOR EACH ROW
    EXECUTE FUNCTION update_modified_column();

-- 9. 插入一些示例数据
INSERT INTO map_markers (name, type, description, latitude, longitude, address, city, raw_input)
VALUES
    ('天安门', 'other', '北京标志性建筑', 39.9073, 116.3972, '北京市东城区天安门广场', '北京', '天安门'),
    ('故宫', 'other', '明清两代皇家宫殿', 39.9163, 116.3972, '北京市东城区景山前街4号', '北京', '故宫博物院'),
    ('三里屯', 'restaurant', '北京著名商圈，餐厅众多', 39.9388, 116.4550, '北京市朝阳区三里屯路', '北京', '三里屯附近的餐厅'),
    ('国贸', 'shop', '北京CBD核心区', 39.9090, 116.4614, '北京市朝阳区建国门外大街1号', '北京', '国贸附近的商店'),
    ('陆家嘴', 'other', '上海金融中心', 31.2397, 121.4998, '上海市浦东新区陆家嘴环路', '上海', '上海陆家嘴'),
    ('外滩', 'other', '上海标志性景观', 31.2406, 121.4902, '上海市黄浦区中山东一路', '上海', '上海外滩'),
    ('西湖', 'park', '杭州著名湖泊公园', 30.2463, 120.1480, '杭州市西湖区西湖风景名胜区', '杭州', '杭州西湖'),
    ('解放碑', 'shop', '重庆商业中心', 29.5589, 106.5782, '重庆市渝中区解放碑步行街', '重庆', '重庆解放碑附近商店');

-- 注意：location字段通过触发器或应用层从latitude/longitude自动生成
-- 如果需要手动更新location字段（针对已有数据），运行以下SQL：
UPDATE map_markers SET location = ST_SetSRID(ST_MakePoint(longitude, latitude), 4326) WHERE location IS NULL;

-- 10. 验证数据
SELECT id, name, type, ST_AsText(location) as wkt, address FROM map_markers;
