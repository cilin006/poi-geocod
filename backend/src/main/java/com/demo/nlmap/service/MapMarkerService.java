package com.demo.nlmap.service;

import com.demo.nlmap.entity.MapMarker;
import com.demo.nlmap.mapper.MapMarkerMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 地图标注服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MapMarkerService {

    private final MapMarkerMapper mapMarkerMapper;
    private final GeometryFactory geometryFactory = new GeometryFactory(new PrecisionModel(), 4326);

    /**
     * 保存标注
     */
    public MapMarker saveMarker(MapMarker marker) {
        // 创建PostGIS Point (注意: PostGIS使用 longitude, latitude 顺序)
        Point point = geometryFactory.createPoint(new Coordinate(marker.getLongitude(), marker.getLatitude()));
        marker.setLocation(point);
        marker.setCreateTime(LocalDateTime.now());
        marker.setUpdateTime(LocalDateTime.now());

        mapMarkerMapper.insert(marker);
        log.info("保存标注: {}, 坐标: [{}, {}]", marker.getName(), marker.getLatitude(), marker.getLongitude());
        return marker;
    }

    /**
     * 根据ID获取标注
     */
    public MapMarker getMarkerById(Long id) {
        return mapMarkerMapper.selectById(id);
    }

    /**
     * 获取所有标注
     */
    public List<MapMarker> getAllMarkers() {
        return mapMarkerMapper.selectList(null);
    }

    /**
     * 获取指定范围内的标注
     * @param lat 中心点纬度
     * @param lng 中心点经度
     * @param radiusMeters 半径(米)
     */
    public List<MapMarker> getMarkersWithinRadius(Double lat, Double lng, Double radiusMeters) {
        return mapMarkerMapper.findWithinRadius(lat, lng, radiusMeters).stream()
                .map(this::mapToMarker)
                .toList();
    }

    /**
     * 根据城市获取标注
     */
    public List<MapMarker> getMarkersByCity(String city) {
        return mapMarkerMapper.findByCity(city).stream()
                .map(this::mapToMarker)
                .toList();
    }

    /**
     * 删除标注
     */
    public boolean deleteMarker(Long id) {
        return mapMarkerMapper.deleteById(id) > 0;
    }

    private MapMarker mapToMarker(java.util.Map<String, Object> row) {
        MapMarker marker = new MapMarker();
        marker.setId(((Number) row.get("id")).longValue());
        marker.setName((String) row.get("name"));
        marker.setType((String) row.get("type"));
        marker.setDescription((String) row.get("description"));
        marker.setLatitude((Double) row.get("latitude"));
        marker.setLongitude((Double) row.get("longitude"));
        marker.setAddress((String) row.get("address"));
        marker.setCity((String) row.get("city"));
        marker.setRawInput((String) row.get("raw_input"));
        marker.setCreateTime(row.get("create_time") != null ?
                ((java.sql.Timestamp) row.get("create_time")).toLocalDateTime() : null);
        return marker;
    }
}
