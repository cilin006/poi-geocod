package com.demo.nlmap.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 自然语言解析服务
 * 解析用户输入的自然语言，提取地理位置和类型信息
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NlpParserService {

    /**
     * 解析结果
     */
    public record ParseResult(
            String location,      // 提取的地点
            String type,          // 标注类型
            Double radius          // 搜索半径(米)，可选
    ) {}

    // 地点类型关键词映射
    private static final Map<String, String> TYPE_KEYWORDS = new HashMap<>();
    static {
        TYPE_KEYWORDS.put("餐厅", "restaurant");
        TYPE_KEYWORDS.put("饭店", "restaurant");
        TYPE_KEYWORDS.put("饭馆", "restaurant");
        TYPE_KEYWORDS.put("餐馆", "restaurant");
        TYPE_KEYWORDS.put("酒楼", "restaurant");
        TYPE_KEYWORDS.put("美食", "restaurant");

        TYPE_KEYWORDS.put("酒店", "hotel");
        TYPE_KEYWORDS.put("宾馆", "hotel");
        TYPE_KEYWORDS.put("旅馆", "hotel");
        TYPE_KEYWORDS.put("民宿", "hotel");

        TYPE_KEYWORDS.put("医院", "hospital");
        TYPE_KEYWORDS.put("诊所", "hospital");
        TYPE_KEYWORDS.put("药店", "hospital");

        TYPE_KEYWORDS.put("学校", "school");
        TYPE_KEYWORDS.put("大学", "school");
        TYPE_KEYWORDS.put("学院", "school");
        TYPE_KEYWORDS.put("中学", "school");
        TYPE_KEYWORDS.put("小学", "school");

        TYPE_KEYWORDS.put("公园", "park");
        TYPE_KEYWORDS.put("广场", "park");
        TYPE_KEYWORDS.put("景区", "park");

        TYPE_KEYWORDS.put("商店", "shop");
        TYPE_KEYWORDS.put("超市", "shop");
        TYPE_KEYWORDS.put("商场", "shop");
        TYPE_KEYWORDS.put("便利店", "shop");
        TYPE_KEYWORDS.put("银行", "shop");
    }

    // 常见城市和区域
    private static final Set<String> KNOWN_LOCATIONS = new HashSet<>();
    static {
        KNOWN_LOCATIONS.add("北京");
        KNOWN_LOCATIONS.add("上海");
        KNOWN_LOCATIONS.add("广州");
        KNOWN_LOCATIONS.add("深圳");
        KNOWN_LOCATIONS.add("杭州");
        KNOWN_LOCATIONS.add("成都");
        KNOWN_LOCATIONS.add("武汉");
        KNOWN_LOCATIONS.add("西安");
        KNOWN_LOCATIONS.add("南京");
        KNOWN_LOCATIONS.add("重庆");
        KNOWN_LOCATIONS.add("天津");
        KNOWN_LOCATIONS.add("苏州");
        KNOWN_LOCATIONS.add("长沙");
        KNOWN_LOCATIONS.add("郑州");
        KNOWN_LOCATIONS.add("青岛");
        KNOWN_LOCATIONS.add("沈阳");
        KNOWN_LOCATIONS.add("大连");
        KNOWN_LOCATIONS.add("厦门");
        KNOWN_LOCATIONS.add("宁波");
        KNOWN_LOCATIONS.add("济南");
        KNOWN_LOCATIONS.add("哈尔滨");
        KNOWN_LOCATIONS.add("长春");
        KNOWN_LOCATIONS.add("福州");
        KNOWN_LOCATIONS.add("石家庄");
        KNOWN_LOCATIONS.add("合肥");
        KNOWN_LOCATIONS.add("昆明");
        KNOWN_LOCATIONS.add("太原");
        KNOWN_LOCATIONS.add("南昌");
        KNOWN_LOCATIONS.add("贵阳");
        KNOWN_LOCATIONS.add("南宁");
        KNOWN_LOCATIONS.add("海口");
        KNOWN_LOCATIONS.add("兰州");
        KNOWN_LOCATIONS.add("呼和浩特");
        KNOWN_LOCATIONS.add("乌鲁木齐");
        KNOWN_LOCATIONS.add("拉萨");
        KNOWN_LOCATIONS.add("西宁");

        // 添加更多常见地点
        KNOWN_LOCATIONS.add("三里屯");
        KNOWN_LOCATIONS.add("国贸");
        KNOWN_LOCATIONS.add("中关村");
        KNOWN_LOCATIONS.add("陆家嘴");
        KNOWN_LOCATIONS.add("外滩");
        KNOWN_LOCATIONS.add("西湖");
        KNOWN_LOCATIONS.add("解放碑");
        KNOWN_LOCATIONS.add("洪崖洞");
        KNOWN_LOCATIONS.add("天安门");
        KNOWN_LOCATIONS.add("故宫");
        KNOWN_LOCATIONS.add("长城");
        KNOWN_LOCATIONS.add("颐和园");
        KNOWN_LOCATIONS.add("天坛");
        KNOWN_LOCATIONS.add("朝阳公园");
        KNOWN_LOCATIONS.add("世纪公园");
    }

    /**
     * 解析自然语言输入
     * 支持格式：
     * - "北京市朝阳区三里屯附近的餐厅"
     * - "上海外滩附近2公里内的酒店"
     * - "杭州西湖"
     * - "中关村附近的医院"
     */
    public ParseResult parse(String input) {
        log.info("开始解析自然语言输入: {}", input);

        if (input == null || input.trim().isEmpty()) {
            return new ParseResult("", "other", null);
        }

        input = input.trim();

        // 1. 提取搜索半径
        Double radius = extractRadius(input);

        // 2. 提取标注类型
        String type = extractType(input);

        // 3. 提取地点
        String location = extractLocation(input);

        log.info("解析结果 - 地点: {}, 类型: {}, 半径: {}m", location, type, radius);

        return new ParseResult(location, type, radius);
    }

    /**
     * 提取搜索半径
     */
    private Double extractRadius(String input) {
        // 匹配 "附近", "周围", "以内", "之内" (默认500米)
        if (input.contains("附近") || input.contains("周围")) {
            // 检查是否有具体数值
            Pattern pattern = Pattern.compile("(\\d+)\\s*(公里|km|KM|千米|米|m|M)");
            Matcher matcher = pattern.matcher(input);
            if (matcher.find()) {
                int value = Integer.parseInt(matcher.group(1));
                String unit = matcher.group(2);
                if (unit.equals("公里") || unit.equals("km") || unit.equals("KM") || unit.equals("千米")) {
                    return value * 1000.0; // 转换为米
                }
                return value * 1.0;
            }
            return 1000.0; // 默认1公里
        }

        // 匹配 "以内", "之内"
        Pattern pattern = Pattern.compile("(\\d+)\\s*(公里|km|千米|以内|之内)");
        Matcher matcher = pattern.matcher(input);
        if (matcher.find()) {
            int value = Integer.parseInt(matcher.group(1));
            return value * 1000.0;
        }

        return null;
    }

    /**
     * 提取标注类型
     */
    private String extractType(String input) {
        for (Map.Entry<String, String> entry : TYPE_KEYWORDS.entrySet()) {
            if (input.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return "other";
    }

    /**
     * 提取地点
     */
    private String extractLocation(String input) {
        String location = input;

        // 移除类型词
        for (String typeKeyword : TYPE_KEYWORDS.keySet()) {
            location = location.replace(typeKeyword, "");
        }

        // 移除范围词
        location = location.replace("附近", "")
                .replace("周围", "")
                .replace("以内", "")
                .replace("之内", "")
                .replace("附近", "")
                .replace("附近", "");

        // 移除数字和单位
        location = location.replaceAll("\\d+\\s*(公里|km|KM|千米|米|m|M)", "");
        location = location.replaceAll("\\d+\\s*(以内|之内|的地方)", "");

        // 清理多余的空格和标点
        location = location.trim()
                .replaceAll("\\s+", " ")
                .replaceAll("[,，]+$", "")
                .replaceAll("^[,，]+", "");

        // 如果为空，尝试从已知地点中匹配
        if (location.isEmpty()) {
            for (String knownLocation : KNOWN_LOCATIONS) {
                if (input.contains(knownLocation)) {
                    return knownLocation;
                }
            }
        }

        return location;
    }
}
