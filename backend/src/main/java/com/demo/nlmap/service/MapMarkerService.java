package com.demo.nlmap.service;

import com.demo.nlmap.entity.MapMarker;
import com.demo.nlmap.mapper.MapMarkerMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

    /**
     * 保存标注
     */
    public MapMarker saveMarker(MapMarker marker) {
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
        return mapMarkerMapper.findById(id);
    }

    /**
     * 获取所有标注
     */
    public List<MapMarker> getAllMarkers() {
        return mapMarkerMapper.findAll();
    }

    /**
     * 获取指定范围内的标注
     * @param lat 中心点纬度
     * @param lng 中心点经度
     * @param radiusMeters 半径(米)
     */
    public List<MapMarker> getMarkersWithinRadius(Double lat, Double lng, Double radiusMeters) {
        return mapMarkerMapper.findWithinRadius(lat, lng, radiusMeters);
    }

    /**
     * 根据城市获取标注
     */
    public List<MapMarker> getMarkersByCity(String city) {
        return mapMarkerMapper.findByCity(city);
    }

    /**
     * 删除标注
     */
    public boolean deleteMarker(Long id) {
        return mapMarkerMapper.deleteById(id) > 0;
    }
}
