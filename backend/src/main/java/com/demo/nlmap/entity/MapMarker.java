package com.demo.nlmap.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import org.locationtech.jts.geom.Point;

import java.time.LocalDateTime;

/**
 * 地图标注实体类
 */
@Data
@TableName("map_markers")
public class MapMarker {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 标注名称
     */
    private String name;

    /**
     * 标注类型：restaurant(餐厅), hotel(酒店), hospital(医院), school(学校), park(公园), shop(商店), other(其他)
     */
    private String type;

    /**
     * 详细描述
     */
    private String description;

    /**
     * 地理坐标点 (PostGIS Point)
     */
    private Point location;

    /**
     * 纬度
     */
    private Double latitude;

    /**
     * 经度
     */
    private Double longitude;

    /**
     * 地址
     */
    private String address;

    /**
     * 所属城市
     */
    private String city;

    /**
     * 原始自然语言输入
     */
    private String rawInput;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
