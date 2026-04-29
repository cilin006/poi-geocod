<template>
  <div class="app-container">
    <!-- 头部 -->
    <header class="header">
      <h1>🗺️ 自然语言地图标注</h1>
      <p class="subtitle">输入自然语言描述，智能解析并在地图上标注位置</p>
    </header>

    <div class="main-content">
      <!-- 左侧：搜索面板 -->
      <aside class="sidebar">
        <!-- 输入框 -->
        <div class="input-section">
          <h2>📍 输入位置描述</h2>
          <div class="input-group">
            <input
              v-model="inputText"
              @keyup.enter="submitQuery"
              placeholder="例如：北京市朝阳区三里屯附近的餐厅"
              class="input-field"
            />
            <button @click="submitQuery" :disabled="loading" class="submit-btn">
              {{ loading ? '解析中...' : '搜索' }}
            </button>
          </div>
        </div>

        <!-- 解析结果显示 -->
        <div v-if="parseResult" class="result-section">
          <h3>📊 解析结果</h3>
          <div class="parse-result">
            <div class="result-item">
              <span class="label">提取地点:</span>
              <span class="value">{{ parseResult.location }}</span>
            </div>
            <div class="result-item">
              <span class="label">标注类型:</span>
              <span class="value type-badge" :class="parseResult.type">
                {{ getTypeLabel(parseResult.type) }}
              </span>
            </div>
            <div class="result-item" v-if="parseResult.radius">
              <span class="label">搜索半径:</span>
              <span class="value">{{ parseResult.radius }}米</span>
            </div>
            <div class="result-item">
              <span class="label">坐标:</span>
              <span class="value">{{ currentCoords[0]?.toFixed(6) }}, {{ currentCoords[1]?.toFixed(6) }}</span>
            </div>
          </div>
        </div>

        <!-- 标注列表 -->
        <div class="markers-section">
          <h3>📌 已添加标注 ({{ markers.length }})</h3>
          <div class="marker-list">
            <div
              v-for="marker in markers"
              :key="marker.id"
              class="marker-item"
              :class="{ active: selectedMarker?.id === marker.id }"
              @click="focusMarker(marker)"
            >
              <span class="marker-icon">{{ getMarkerIcon(marker.type) }}</span>
              <div class="marker-info">
                <div class="marker-name">{{ marker.name }}</div>
                <div class="marker-address">{{ marker.address }}</div>
              </div>
              <button class="delete-btn" @click.stop="deleteMarker(marker.id)">×</button>
            </div>
            <div v-if="markers.length === 0" class="empty-state">
              暂无标注，试试输入上面的描述吧！
            </div>
          </div>
        </div>

        <!-- 示例提示 -->
        <div class="examples-section">
          <h4>💡 示例输入</h4>
          <div class="examples">
            <button
              v-for="example in examples"
              :key="example"
              @click="inputText = example"
              class="example-btn"
            >
              {{ example }}
            </button>
          </div>
        </div>
      </aside>

      <!-- 右侧：地图 -->
      <main class="map-container">
        <div id="map" ref="mapContainer"></div>

        <!-- 地图控制 -->
        <div class="map-controls">
          <button @click="resetView" class="control-btn" title="重置视图">
            🏠
          </button>
          <button @click="clearAllMarkers" class="control-btn" title="清空标注">
            🗑️
          </button>
        </div>

        <!-- 加载提示 -->
        <div v-if="loading" class="loading-overlay">
          <div class="spinner"></div>
          <span>正在解析...</span>
        </div>
      </main>
    </div>

    <!-- 提示消息 -->
    <Transition name="toast">
      <div v-if="toast.show" class="toast" :class="toast.type">
        {{ toast.message }}
      </div>
    </Transition>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import L from 'leaflet'
import axios from 'axios'

// API 基础URL
const API_BASE = '/api/markers'

// 状态
const mapContainer = ref(null)
const inputText = ref('')
const markers = ref([])
const parseResult = ref(null)
const selectedMarker = ref(null)
const loading = ref(false)
const currentCoords = ref(null)
let map = null
let markerLayer = null
const leafletMarkers = {}

// 地图图标
const markerIcons = {
  restaurant: '🍽️',
  hotel: '🏨',
  hospital: '🏥',
  school: '🏫',
  park: '🌳',
  shop: '🛒',
  other: '📍'
}

// 示例输入
const examples = [
  '北京市朝阳区三里屯附近的餐厅',
  '上海陆家嘴附近的酒店',
  '杭州西湖附近的公园',
  '深圳南山附近的学校',
  '成都宽窄巷子附近美食'
]

// Toast 提示
const toast = ref({ show: false, message: '', type: 'success' })

function showToast(message, type = 'success') {
  toast.value = { show: true, message, type }
  setTimeout(() => {
    toast.value.show = false
  }, 3000)
}

// 初始化地图
function initMap() {
  map = L.map('map').setView([39.9042, 116.4074], 12)

  // 添加底图
 /* L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    attribution: '© OpenStreetMap'
  }).addTo(map)*/
  
 L.tileLayer('https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}', {
  subdomains: ['1','2','3','4'], // 子域名负载均衡
  maxZoom: 18,
  attribution: '&copy; <a href="https://ditu.amap.com/">高德地图</a>'
}).addTo(map);
  
  

  // 创建标注图层组
  markerLayer = L.layerGroup().addTo(map)
}

// 提交查询
async function submitQuery() {
  if (!inputText.value.trim()) {
    showToast('请输入位置描述', 'warning')
    return
  }

  loading.value = true

  try {
    const response = await axios.post(`${API_BASE}/nl`, {
      input: inputText.value
    })

    if (response.data.success) {
      const marker = response.data.marker
      markers.value.push(marker)
      parseResult.value = {
        location: response.data.parsedLocation,
        type: response.data.parsedType,
        radius: response.data.radius
      }
      currentCoords.value = [marker.latitude, marker.longitude]

      // 在地图上添加标注
      addMarkerToMap(marker)

      // 移动到标注位置
      map.setView([marker.latitude, marker.longitude], 15)

      showToast('标注添加成功！')
    }
  } catch (error) {
    console.error('请求失败:', error)
    showToast('请求失败，请检查后端服务是否启动', 'error')
  } finally {
    loading.value = false
  }
}

// 添加标注到地图
function addMarkerToMap(marker) {
  const icon = L.divIcon({
    html: `<div style="font-size: 24px;">${getMarkerIcon(marker.type)}</div>`,
    className: 'custom-marker',
    iconSize: [32, 32],
    iconAnchor: [16, 32]
  })

  const leafletMarker = L.marker([marker.latitude, marker.longitude], { icon })
    .addTo(map)

  // 绑定弹出框
  leafletMarker.bindPopup(`
    <div style="min-width: 150px;">
      <strong>${marker.name}</strong><br/>
      <span>${getTypeLabel(marker.type)}</span><br/>
      <small>${marker.address || ''}</small><br/>
      <small style="color: #666;">${marker.rawInput || ''}</small>
    </div>
  `)

  leafletMarkers[marker.id] = leafletMarker
  markerLayer.addLayer(leafletMarker)
}

// 聚焦标注
function focusMarker(marker) {
  selectedMarker.value = marker
  map.setView([marker.latitude, marker.longitude], 15)

  if (leafletMarkers[marker.id]) {
    leafletMarkers[marker.id].openPopup()
  }
}

// 删除标注
async function deleteMarker(id) {
  try {
    await axios.delete(`${API_BASE}/${id}`)
    markers.value = markers.value.filter(m => m.id !== id)

    if (leafletMarkers[id]) {
      markerLayer.removeLayer(leafletMarkers[id])
      delete leafletMarkers[id]
    }

    showToast('标注已删除')
  } catch (error) {
    showToast('删除失败', 'error')
  }
}

// 清空所有标注
async function clearAllMarkers() {
  for (const marker of markers.value) {
    try {
      await axios.delete(`${API_BASE}/${marker.id}`)
    } catch (e) {
      console.error('删除失败:', e)
    }
  }

  markers.value = []
  markerLayer.clearLayers()
  Object.keys(leafletMarkers).forEach(key => delete leafletMarkers[key])

  showToast('已清空所有标注')
}

// 重置视图
function resetView() {
  map.setView([39.9042, 116.4074], 12)
}

// 加载已有标注
async function loadMarkers() {
  try {
    const response = await axios.get(API_BASE)
    markers.value = response.data

    markers.value.forEach(marker => {
      addMarkerToMap(marker)
    })
  } catch (error) {
    console.error('加载标注失败:', error)
  }
}

// 获取类型标签
function getTypeLabel(type) {
  const labels = {
    restaurant: '🍽️ 餐厅',
    hotel: '🏨 酒店',
    hospital: '🏥 医院',
    school: '🏫 学校',
    park: '🌳 公园',
    shop: '🛒 商店',
    other: '📍 其他'
  }
  return labels[type] || '📍 其他'
}

// 获取标注图标
function getMarkerIcon(type) {
  return markerIcons[type] || markerIcons.other
}

onMounted(async () => {
  await nextTick()
  initMap()
  loadMarkers()
})

onUnmounted(() => {
  if (map) {
    map.remove()
  }
})
</script>

<style scoped>
.app-container {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #f5f7fa;
}

.header {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  padding: 20px 30px;
  text-align: center;
}

.header h1 {
  font-size: 24px;
  margin-bottom: 8px;
}

.subtitle {
  font-size: 14px;
  opacity: 0.9;
}

.main-content {
  display: flex;
  flex: 1;
  overflow: hidden;
}

.sidebar {
  width: 360px;
  background: white;
  padding: 20px;
  overflow-y: auto;
  box-shadow: 2px 0 10px rgba(0,0,0,0.1);
  z-index: 1000;
}

.sidebar h2 {
  font-size: 16px;
  margin-bottom: 12px;
  color: #333;
}

.sidebar h3 {
  font-size: 14px;
  margin: 16px 0 12px;
  color: #666;
  border-bottom: 1px solid #eee;
  padding-bottom: 8px;
}

.sidebar h4 {
  font-size: 13px;
  margin: 12px 0 8px;
  color: #888;
}

.input-section {
  margin-bottom: 16px;
}

.input-group {
  display: flex;
  gap: 8px;
}

.input-field {
  flex: 1;
  padding: 12px;
  border: 2px solid #e0e0e0;
  border-radius: 8px;
  font-size: 14px;
  transition: border-color 0.3s;
}

.input-field:focus {
  outline: none;
  border-color: #667eea;
}

.submit-btn {
  padding: 12px 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 600;
  transition: transform 0.2s, opacity 0.2s;
}

.submit-btn:hover:not(:disabled) {
  transform: translateY(-2px);
}

.submit-btn:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.result-section {
  background: #f8f9ff;
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 16px;
}

.parse-result {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.result-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.result-item .label {
  color: #666;
  font-size: 13px;
  min-width: 70px;
}

.result-item .value {
  color: #333;
  font-size: 13px;
  font-weight: 500;
}

.type-badge {
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
}

.type-badge.restaurant { background: #ffeaa7; color: #d63031; }
.type-badge.hotel { background: #74b9ff; color: #0984e3; }
.type-badge.hospital { background: #ff7675; color: #d63031; }
.type-badge.school { background: #a29bfe; color: #6c5ce7; }
.type-badge.park { background: #55efc4; color: #00b894; }
.type-badge.shop { background: #fab1a0; color: #e17055; }
.type-badge.other { background: #dfe6e9; color: #636e72; }

.markers-section {
  flex: 1;
}

.marker-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 300px;
  overflow-y: auto;
}

.marker-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  background: #f8f9fa;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  border: 2px solid transparent;
}

.marker-item:hover {
  background: #e8f4f8;
  border-color: #b8e0ec;
}

.marker-item.active {
  border-color: #667eea;
  background: #f0f3ff;
}

.marker-icon {
  font-size: 20px;
}

.marker-info {
  flex: 1;
  min-width: 0;
}

.marker-name {
  font-size: 13px;
  font-weight: 500;
  color: #333;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.marker-address {
  font-size: 11px;
  color: #888;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.delete-btn {
  width: 24px;
  height: 24px;
  border: none;
  background: #ff6b6b;
  color: white;
  border-radius: 50%;
  cursor: pointer;
  font-size: 16px;
  line-height: 1;
  opacity: 0.7;
  transition: opacity 0.2s;
}

.delete-btn:hover {
  opacity: 1;
}

.empty-state {
  text-align: center;
  padding: 20px;
  color: #999;
  font-size: 13px;
}

.examples {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.example-btn {
  padding: 6px 10px;
  background: #f0f0f0;
  border: none;
  border-radius: 16px;
  font-size: 12px;
  color: #666;
  cursor: pointer;
  transition: all 0.2s;
}

.example-btn:hover {
  background: #e0e0e0;
  color: #333;
}

.map-container {
  flex: 1;
  position: relative;
}

#map {
  width: 100%;
  height: 100%;
}

.map-controls {
  position: absolute;
  top: 20px;
  right: 20px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  z-index: 1000;
}

.control-btn {
  width: 40px;
  height: 40px;
  background: white;
  border: none;
  border-radius: 8px;
  box-shadow: 0 2px 10px rgba(0,0,0,0.15);
  cursor: pointer;
  font-size: 18px;
  transition: transform 0.2s;
}

.control-btn:hover {
  transform: scale(1.1);
}

.loading-overlay {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  background: rgba(255,255,255,0.95);
  padding: 20px 30px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  gap: 12px;
  box-shadow: 0 4px 20px rgba(0,0,0,0.15);
  z-index: 1000;
}

.spinner {
  width: 24px;
  height: 24px;
  border: 3px solid #f3f3f3;
  border-top: 3px solid #667eea;
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

.toast {
  position: fixed;
  bottom: 30px;
  left: 50%;
  transform: translateX(-50%);
  padding: 12px 24px;
  border-radius: 8px;
  color: white;
  font-size: 14px;
  z-index: 9999;
  box-shadow: 0 4px 12px rgba(0,0,0,0.15);
}

.toast.success { background: #00b894; }
.toast.error { background: #d63031; }
.toast.warning { background: #fdcb6e; color: #333; }

.toast-enter-active, .toast-leave-active {
  transition: all 0.3s ease;
}

.toast-enter-from, .toast-leave-to {
  opacity: 0;
  transform: translateX(-50%) translateY(20px);
}

:deep(.custom-marker) {
  background: transparent;
  border: none;
}
</style>
