package com.demo.nlmap.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 地理编码服务
 * 使用高德地图API进行地理编码
 */
@Slf4j
@Service
public class GeocodingService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    // 高德地图 API Key（需要去高德开放平台申请：https://lbs.amap.com/）
    // 免费版每日5000次调用额度
    @Value("${geocoding.amap.key:}")
    private String amapKey ;

    // 高德地图地理编码API地址
    private static final String AMAP_GEOCODE_URL = "https://restapi.amap.com/v3/geocode/geo";

    // 内置的预设坐标 (用于没有API或API不可用时作为备选)
    private static final Map<String, double[]> PRESET_COORDINATES = new HashMap<>();
    static {
        // 预设地点坐标 [纬度, 经度]
        PRESET_COORDINATES.put("北京市", new double[]{39.9042, 116.4074});
        PRESET_COORDINATES.put("北京", new double[]{39.9042, 116.4074});
        PRESET_COORDINATES.put("天安门", new double[]{39.9073, 116.3972});
        PRESET_COORDINATES.put("故宫", new double[]{39.9163, 116.3972});
        PRESET_COORDINATES.put("三里屯", new double[]{39.9388, 116.4550});
        PRESET_COORDINATES.put("国贸", new double[]{39.9090, 116.4614});
        PRESET_COORDINATES.put("中关村", new double[]{39.9830, 116.3120});
        PRESET_COORDINATES.put("朝阳公园", new double[]{39.9320, 116.4650});
        PRESET_COORDINATES.put("上海", new double[]{31.2304, 121.4737});
        PRESET_COORDINATES.put("陆家嘴", new double[]{31.2397, 121.4998});
        PRESET_COORDINATES.put("外滩", new double[]{31.2406, 121.4902});
        PRESET_COORDINATES.put("黄浦江", new double[]{31.2350, 121.4950});
        PRESET_COORDINATES.put("广州", new double[]{23.1291, 113.2644});
        PRESET_COORDINATES.put("深圳", new double[]{22.5431, 114.0579});
        PRESET_COORDINATES.put("杭州", new double[]{30.2741, 120.1551});
        PRESET_COORDINATES.put("西湖", new double[]{30.2463, 120.1480});
        PRESET_COORDINATES.put("成都", new double[]{30.5728, 104.0668});
        PRESET_COORDINATES.put("武汉", new double[]{30.5928, 114.3055});
        PRESET_COORDINATES.put("西安", new double[]{34.3416, 108.9398});
        PRESET_COORDINATES.put("南京", new double[]{32.0603, 118.7969});
        PRESET_COORDINATES.put("重庆", new double[]{29.5630, 106.5516});
        PRESET_COORDINATES.put("天津", new double[]{39.3434, 117.3616});
        PRESET_COORDINATES.put("苏州", new double[]{31.2989, 120.5853});
        PRESET_COORDINATES.put("长沙", new double[]{28.2282, 112.9388});
        PRESET_COORDINATES.put("郑州", new double[]{34.7466, 113.6253});
        PRESET_COORDINATES.put("青岛", new double[]{36.0671, 120.3826});
        PRESET_COORDINATES.put("沈阳", new double[]{41.8057, 123.4328});
        PRESET_COORDINATES.put("大连", new double[]{38.9140, 121.6147});
        PRESET_COORDINATES.put("厦门", new double[]{24.4798, 118.0894});
        PRESET_COORDINATES.put("宁波", new double[]{29.8683, 121.5440});
        PRESET_COORDINATES.put("济南", new double[]{36.6512, 117.1201});
        PRESET_COORDINATES.put("哈尔滨", new double[]{45.8038, 126.5340});
        PRESET_COORDINATES.put("福州", new double[]{26.0753, 119.2965});
        PRESET_COORDINATES.put("石家庄", new double[]{38.0428, 114.5149});
        PRESET_COORDINATES.put("合肥", new double[]{31.8206, 117.2272});
        PRESET_COORDINATES.put("昆明", new double[]{25.0406, 102.7129});
        PRESET_COORDINATES.put("太原", new double[]{37.8706, 112.5489});
        PRESET_COORDINATES.put("南昌", new double[]{28.6829, 115.8579});
        PRESET_COORDINATES.put("贵阳", new double[]{26.6470, 106.6302});
        PRESET_COORDINATES.put("南宁", new double[]{22.8170, 108.3665});
        PRESET_COORDINATES.put("海口", new double[]{20.0444, 110.1999});
        PRESET_COORDINATES.put("兰州", new double[]{36.0611, 103.8343});
        PRESET_COORDINATES.put("呼和浩特", new double[]{40.8424, 111.7490});
        PRESET_COORDINATES.put("乌鲁木齐", new double[]{43.8256, 87.6168});
        PRESET_COORDINATES.put("拉萨", new double[]{29.6500, 91.1000});
        PRESET_COORDINATES.put("西宁", new double[]{36.6171, 101.7782});
        PRESET_COORDINATES.put("洪崖洞", new double[]{29.5626, 106.5828});
        PRESET_COORDINATES.put("解放碑", new double[]{29.5589, 106.5782});
        PRESET_COORDINATES.put("长城", new double[]{40.3580, 116.5700});
        PRESET_COORDINATES.put("颐和园", new double[]{39.9993, 116.4650});
        PRESET_COORDINATES.put("天坛", new double[]{39.8820, 116.4060});
        PRESET_COORDINATES.put("世纪公园", new double[]{31.2190, 121.5520});
    }

    /**
     * 地理编码：将地址转换为经纬度
     * @param address 地址
     * @return [纬度, 经度] 或 null
     */
    public double[] geocode(String address) {
        log.info("地理编码请求: {}", address);

        if (address == null || address.trim().isEmpty()) {
            return null;
        }

        // 1. 先检查预设坐标
        for (String key : PRESET_COORDINATES.keySet()) {
            if (address.contains(key)) {
                log.info("使用预设坐标: {} -> [{}, {}]", key,
                    PRESET_COORDINATES.get(key)[0], PRESET_COORDINATES.get(key)[1]);
                return PRESET_COORDINATES.get(key);
            }
        }
       
        // 2. 如果配置了高德API Key，使用高德服务
        if (amapKey != null && !amapKey.trim().isEmpty()) {
            try {
                double[] coords = geocodeWithAmap(address);
                if (coords != null) {
                    return coords;
                }
            } catch (Exception e) {
                log.warn("高德API调用失败: {}", e.getMessage());
            }
        } else {
            log.warn("未配置高德API Key，请配置 geocoding.amap.key");
        }

        // 3. 返回北京市中心作为默认值
        log.warn("无法解析地址 '{}'，使用默认坐标", address);
        return new double[]{39.9042, 116.4074};
    }

    /**
     * 使用高德地图API进行地理编码
     * @param address 地址
     * @return [纬度, 经度]
     */
    private double[] geocodeWithAmap(String address) throws Exception {
        String encodedAddress = java.net.URLEncoder.encode(address, StandardCharsets.UTF_8);
        String url = AMAP_GEOCODE_URL + "?key=" + amapKey + "&address=" + encodedAddress;

        log.info("高德API请求: {}", url);

        try (CloseableHttpClient client = HttpClients.createDefault()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("User-Agent", "NLMapDemo/1.0");

            try (CloseableHttpResponse response = client.execute(request)) {
                String body = new String(response.getEntity().getContent().readAllBytes(), StandardCharsets.UTF_8);
                log.info("高德API响应: {}", body);

                JsonNode root = objectMapper.readTree(body);
                String status = root.has("status") ? root.get("status").asText() : "0";

                if ("1".equals(status)) {
                    JsonNode geocodes = root.get("geocodes");
                    if (geocodes != null && geocodes.isArray() && geocodes.size() > 0) {
                        JsonNode firstResult = geocodes.get(0);
                        String location = firstResult.get("location").asText();

                        // 高德返回的是 "经度,纬度"，需要拆分
                        String[] parts = location.split(",");
                        if (parts.length == 2) {
                            double longitude = Double.parseDouble(parts[0]);  // 经度
                            double latitude = Double.parseDouble(parts[1]);   // 纬度

                            log.info("高德解析成功: {} -> [纬度: {}, 经度: {}]", address, latitude, longitude);
                            // 返回 [纬度, 经度] 顺序，与Leaflet兼容
                            return new double[]{latitude, longitude};
                        }
                    }
                } else {
                    String info = root.has("info") ? root.get("info").asText() : "未知错误";
                    log.warn("高德API返回错误: {}", info);
                }
            }
        }

        return null;
    }

    /**
     * 逆地理编码：将经纬度转换为地址
     */
    public String reverseGeocode(double lat, double lon) {
        // 使用高德逆地理编码API
        String url = "https://restapi.amap.com/v3/geocode/regeo?key=" + amapKey +
                    "&location=" + lon + "," + lat;

        try (CloseableHttpClient client = HttpClients.createDefault()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("User-Agent", "NLMapDemo/1.0");

            try (CloseableHttpResponse response = client.execute(request)) {
                String body = new String(response.getEntity().getContent().readAllBytes(), StandardCharsets.UTF_8);
                JsonNode root = objectMapper.readTree(body);

                if ("1".equals(root.has("status") ? root.get("status").asText() : "0")) {
                    JsonNode regeocode = root.get("regeocode");
                    if (regeocode != null && regeocode.has("formatted_address")) {
                        return regeocode.get("formatted_address").asText();
                    }
                }
            }
        } catch (Exception e) {
            log.warn("逆地理编码失败: {}", e.getMessage());
        }

        return "未知地址";
    }

    /**
     * 设置API Key（如果不想用配置文件）
     */
    public void setAmapKey(String key) {
        this.amapKey = key;
    }
}
