package com.demo.nlmap.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.net.URIEncodedPath;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 地理编码服务
 * 将地址转换为经纬度坐标
 * 使用免费的 Nominatim (OpenStreetMap) 服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GeocodingService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    // Nominatim API 基础URL (OpenStreetMap免费服务)
    private static final String NOMINATIM_BASE_URL = "https://nominatim.openstreetmap.org/search";

    // 内置的预设坐标 (用于没有API或API不可用时)
    private static final java.util.Map<String, double[]> PRESET_COORDINATES = new java.util.HashMap<>();
    static {
        // 预设地点坐标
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
        RESERVED_COORDINATES.put("天津", new double[]{39.3434, 117.3616});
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

        // 2. 尝试使用 Nominatim API
        try {
            return geocodeWithNominatim(address);
        } catch (Exception e) {
            log.warn("Nominatim API 调用失败: {}", e.getMessage());
        }

        // 3. 返回北京市中心作为默认值
        log.warn("无法解析地址 '{}'，使用默认坐标", address);
        return new double[]{39.9042, 116.4074};
    }

    /**
     * 使用 Nominatim API 进行地理编码
     */
    private double[] geocodeWithNominatim(String address) throws Exception {
        String encodedAddress = java.net.URLEncoder.encode(address, StandardCharsets.UTF_8);
        String url = NOMINATIM_BASE_URL + "?q=" + encodedAddress +
                    "&format=json&limit=1";

        try (CloseableHttpClient client = HttpClients.createDefault()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("User-Agent", "NLMapDemo/1.0");

            try (CloseableHttpResponse response = client.execute(request)) {
                String body = new String(response.getEntity().getContent().readAllBytes(), StandardCharsets.UTF_8);
                JsonNode root = objectMapper.readTree(body);

                if (root.isArray() && root.size() > 0) {
                    JsonNode result = root.get(0);
                    double lat = result.get("lat").asDouble();
                    double lon = result.get("lon").asDouble();
                    log.info("Nominatim 解析成功: {} -> [{}, {}]", address, lat, lon);
                    return new double[]{lat, lon};
                }
            }
        }

        return null;
    }

    /**
     * 逆地理编码：将经纬度转换为地址
     */
    public String reverseGeocode(double lat, double lon) {
        String url = "https://nominatim.openstreetmap.org/reverse?lat=" + lat +
                    "&lon=" + lon + "&format=json";

        try (CloseableHttpClient client = HttpClients.createDefault()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("User-Agent", "NLMapDemo/1.0");

            try (CloseableHttpResponse response = client.execute(request)) {
                String body = new String(response.getEntity().getContent().readAllBytes(), StandardCharsets.UTF_8);
                JsonNode root = objectMapper.readTree(body);

                if (root.has("display_name")) {
                    return root.get("display_name").asText();
                }
            }
        } catch (Exception e) {
            log.warn("逆地理编码失败: {}", e.getMessage());
        }

        return "未知地址";
    }
}
