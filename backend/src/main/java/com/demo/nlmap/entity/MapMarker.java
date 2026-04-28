package com.demo.nlmap.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 地图标注实体类
 */
@Data
public class MapMarker {

    /**
     * 主键ID
     */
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
