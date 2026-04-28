package com.demo.nlmap.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.demo.nlmap.entity.MapMarker;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface MapMarkerMapper extends BaseMapper<MapMarker> {

    /**
     * 查找指定范围内的标注
     */
    @Select("SELECT id, name, type, description, ST_X(location::geometry) as longitude, " +
            "ST_Y(location::geometry) as latitude, address, city, raw_input, create_time " +
            "FROM map_markers " +
            "WHERE ST_DWithin(location::geometry, ST_SetSRID(ST_MakePoint(#{lng}, #{lat}), 4326)::geography, #{radius})")
    List<Map<String, Object>> findWithinRadius(@Param("lat") Double lat, @Param("lng") Double lng, @Param("radius") Double radius);

    /**
     * 查找指定城市的所有标注
     */
    @Select("SELECT id, name, type, description, ST_X(location::geometry) as longitude, " +
            "ST_Y(location::geometry) as latitude, address, city, raw_input, create_time " +
            "FROM map_markers WHERE city = #{city}")
    List<Map<String, Object>> findByCity(@Param("city") String city);
}
