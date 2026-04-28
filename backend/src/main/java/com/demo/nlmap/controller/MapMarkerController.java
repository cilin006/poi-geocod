package com.demo.nlmap.controller;

import com.demo.nlmap.entity.MapMarker;
import com.demo.nlmap.service.GeocodingService;
import com.demo.nlmap.service.MapMarkerService;
import com.demo.nlmap.service.NlpParserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

/**
 * 地图标注 REST API 控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/markers")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class MapMarkerController {

    private final MapMarkerService mapMarkerService;
    private final NlpParserService nlpParserService;
    private final GeocodingService geocodingService;

    /**
     * 自然语言解析并添加标注
     * POST /api/markers/nl
     * Body: { "input": "北京市朝阳区三里屯附近的餐厅" }
     */
    @PostMapping("/nl")
    public ResponseEntity<Map<String, Object>> addMarkerFromNaturalLanguage(@RequestBody Map<String, String> request) {
        String input = request.get("input");
        log.info("收到自然语言请求: {}", input);

        // 1. NLP解析
        NlpParserService.ParseResult parseResult = nlpParserService.parse(input);

        // 2. 地理编码
        double[] coords = geocodingService.geocode(parseResult.location());
        if (coords == null) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "无法解析地址: " + parseResult.location()
            ));
        }

        // 3. 创建标注
        MapMarker marker = new MapMarker();
        marker.setName(parseResult.location() + "_" + parseResult.type());
        marker.setType(parseResult.type());
        marker.setLatitude(coords[0]);
        marker.setLongitude(coords[1]);
        marker.setAddress(parseResult.location());
        marker.setCity(extractCity(parseResult.location()));
        marker.setRawInput(input);
        marker.setDescription("根据自然语言 '" + input + "' 自动创建");

        MapMarker saved = mapMarkerService.saveMarker(marker);

        return ResponseEntity.ok(Map.of(
            "success", true,
            "marker", saved,
            "parsedLocation", parseResult.location(),
            "parsedType", parseResult.type(),
            "radius", parseResult.radius() != null ? parseResult.radius() : 1000
        ));
    }

    /**
     * 获取所有标注
     * GET /api/markers
     */
    @GetMapping
    public ResponseEntity<List<MapMarker>> getAllMarkers() {
        return ResponseEntity.ok(mapMarkerService.getAllMarkers());
    }

    /**
     * 获取指定ID的标注
     * GET /api/markers/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<MapMarker> getMarker(@PathVariable Long id) {
        MapMarker marker = mapMarkerService.getMarkerById(id);
        if (marker == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(marker);
    }

    /**
     * 获取指定范围内的标注
     * GET /api/markers/nearby?lat=39.9&lng=116.4&radius=5000
     */
    @GetMapping("/nearby")
    public ResponseEntity<List<MapMarker>> getNearbyMarkers(
            @RequestParam Double lat,
            @RequestParam Double lng,
            @RequestParam(defaultValue = "5000") Double radius) {
        return ResponseEntity.ok(mapMarkerService.getMarkersWithinRadius(lat, lng, radius));
    }

    /**
     * 按城市获取标注
     * GET /api/markers/city/{city}
     */
    @GetMapping("/city/{city}")
    public ResponseEntity<List<MapMarker>> getMarkersByCity(@PathVariable String city) {
        return ResponseEntity.ok(mapMarkerService.getMarkersByCity(city));
    }

    /**
     * 直接添加标注（不经过NLP解析）
     * POST /api/markers
     */
    @PostMapping
    public ResponseEntity<MapMarker> addMarker(@RequestBody MapMarker marker) {
        return ResponseEntity.ok(mapMarkerService.saveMarker(marker));
    }

    /**
     * 删除标注
     * DELETE /api/markers/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteMarker(@PathVariable Long id) {
        boolean deleted = mapMarkerService.deleteMarker(id);
        return ResponseEntity.ok(Map.of(
            "success", deleted,
            "message", deleted ? "删除成功" : "删除失败，标注不存在"
        ));
    }

    /**
     * NLP解析测试接口
     * POST /api/markers/parse
     */
    @PostMapping("/parse")
    public ResponseEntity<NlpParserService.ParseResult> parseNaturalLanguage(@RequestBody Map<String, String> request) {
        String input = request.get("input");
        return ResponseEntity.ok(nlpParserService.parse(input));
    }

    /**
     * 从地址提取城市名
     */
    private String extractCity(String address) {
        // 简单实现：取地址的前2-4个字符作为城市
        if (address == null || address.length() < 2) {
            return "未知";
        }
        // 去除"市"后缀
        if (address.endsWith("市")) {
            return address.substring(0, address.length() - 1);
        }
        return address.length() > 4 ? address.substring(0, 4) : address;
    }
}
