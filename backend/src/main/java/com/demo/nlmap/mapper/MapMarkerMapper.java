package com.demo.nlmap.mapper;

import com.demo.nlmap.entity.MapMarker;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface MapMarkerMapper {

    @Insert("INSERT INTO map_markers (name, type, description, latitude, longitude, address, city, raw_input, create_time, update_time) " +
            "VALUES (#{name}, #{type}, #{description}, #{latitude}, #{longitude}, #{address}, #{city}, #{rawInput}, #{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(MapMarker marker);

    @Select("SELECT * FROM map_markers WHERE id = #{id}")
    MapMarker findById(@Param("id") Long id);

    @Select("SELECT * FROM map_markers ORDER BY create_time DESC")
    List<MapMarker> findAll();

    @Delete("DELETE FROM map_markers WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    @Select("SELECT id, name, type, description, latitude, longitude, address, city, raw_input, create_time, update_time " +
            "FROM map_markers " +
            "WHERE ST_DWithin(location::geography, ST_SetSRID(ST_MakePoint(#{lng}, #{lat}), 4326)::geography, #{radius})")
    @Results({
        @Result(property = "rawInput", column = "raw_input"),
        @Result(property = "createTime", column = "create_time"),
        @Result(property = "updateTime", column = "update_time")
    })
    List<MapMarker> findWithinRadius(@Param("lat") Double lat, @Param("lng") Double lng, @Param("radius") Double radius);

    @Select("SELECT id, name, type, description, latitude, longitude, address, city, raw_input, create_time, update_time " +
            "FROM map_markers WHERE city = #{city}")
    @Results({
        @Result(property = "rawInput", column = "raw_input"),
        @Result(property = "createTime", column = "create_time"),
        @Result(property = "updateTime", column = "update_time")
    })
    List<MapMarker> findByCity(@Param("city") String city);
}
