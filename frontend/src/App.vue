<template>
  <main class="page-shell">
    <section class="hero-card">
      <div class="hero-copy">
        <span class="tag">Vue 3 + Spring Boot + PostgreSQL</span>
        <h1>图片转 Word / PDF 首版演示</h1>
        <p>
          上传 PNG、JPG 或 WEBP 图片，后端会生成一个带基础样式的 Word 文档和 PDF 文档，并打包成 ZIP 下载。
        </p>

        <div class="status-row">
          <span class="status-pill" :class="healthStatusClass">
            {{ healthLabel }}
          </span>
          <span class="hint">后端健康检查 + 最近转换记录可视化</span>
        </div>
      </div>

      <div class="upload-panel">
        <label class="upload-dropzone" :class="{ active: fileName }">
          <input type="file" accept="image/png,image/jpeg,image/webp" @change="handleFileChange" />
          <div>
            <strong>{{ fileName || '选择一张图片开始转换' }}</strong>
            <p>支持 PNG / JPG / WEBP，建议不超过 15MB</p>
          </div>
        </label>

        <div v-if="previewUrl" class="preview-card">
          <img :src="previewUrl" alt="预览图片" />
        </div>

        <button class="primary-btn" :disabled="!selectedFile || loading" @click="submit">
          {{ loading ? '正在生成中...' : '生成 Word + PDF' }}
        </button>

        <p v-if="message" class="message" :class="messageType">{{ message }}</p>
      </div>
    </section>

    <section class="feature-grid">
      <article>
        <h2>当前已实现</h2>
        <ul>
          <li>Vue 3 单页上传界面</li>
          <li>Java 17 / Spring Boot 文件上传接口</li>
          <li>输出 DOCX + PDF，保留基础版式</li>
          <li>PostgreSQL 转换历史预留并支持最近记录展示</li>
        </ul>
      </article>
      <article>
        <h2>下一步可扩展</h2>
        <ul>
          <li>OCR 识别文字并写入 Word 样式段落</li>
          <li>任务历史记录与用户体系</li>
          <li>多模板主题、页眉页脚、水印</li>
          <li>异步队列与批量文件转换</li>
        </ul>
      </article>
    </section>

    <section class="history-card">
      <div class="history-header">
        <h2>最近转换记录</h2>
        <button class="ghost-btn" @click="loadHistory">刷新</button>
      </div>
      <p v-if="historyLoading" class="hint">正在加载记录...</p>
      <p v-else-if="!history.length" class="hint">暂无记录。接入 PostgreSQL 后，这里会显示最近的转换任务。</p>
      <div v-else class="history-list">
        <article v-for="item in history" :key="item.id" class="history-item">
          <strong>{{ item.originalFilename }}</strong>
          <span>{{ item.outputZipName }}</span>
          <span>{{ item.imageType }} · {{ formatBytes(item.imageSize) }}</span>
          <span>{{ item.createdAt }}</span>
        </article>
      </div>
    </section>
  </main>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { fetchHealth, fetchHistory, uploadImage } from './services/converter'

const selectedFile = ref(null)
const previewUrl = ref('')
const fileName = ref('')
const loading = ref(false)
const message = ref('')
const messageType = ref('info')
const history = ref([])
const historyLoading = ref(false)
const health = ref(null)
const healthError = ref(false)

const healthStatusClass = computed(() => {
  if (healthError.value) return 'danger'
  if (health.value?.status === 'ok') return 'success'
  return 'muted'
})

const healthLabel = computed(() => {
  if (healthError.value) return '后端未连接'
  if (health.value?.status === 'ok') return '后端运行中'
  return '检测中'
})

function clearPreview() {
  if (previewUrl.value) {
    URL.revokeObjectURL(previewUrl.value)
  }
}

function handleFileChange(event) {
  const [file] = event.target.files || []
  clearPreview()
  message.value = ''

  if (!file) {
    selectedFile.value = null
    fileName.value = ''
    previewUrl.value = ''
    return
  }

  selectedFile.value = file
  fileName.value = file.name
  previewUrl.value = URL.createObjectURL(file)
}

function formatBytes(value) {
  if (value == null || Number.isNaN(Number(value))) {
    return '-'
  }
  const size = Number(value)
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / (1024 * 1024)).toFixed(1)} MB`
}

async function loadHistory() {
  historyLoading.value = true
  try {
    history.value = await fetchHistory()
  } finally {
    historyLoading.value = false
  }
}

async function loadHealth() {
  try {
    health.value = await fetchHealth()
    healthError.value = false
  } catch {
    healthError.value = true
  }
}

async function submit() {
  if (!selectedFile.value) {
    return
  }

  loading.value = true
  message.value = ''

  try {
    const blob = await uploadImage(selectedFile.value)
    const link = document.createElement('a')
    const downloadUrl = URL.createObjectURL(blob)
    link.href = downloadUrl
    link.download = `${fileName.value.replace(/\.[^.]+$/, '') || 'converted-image'}-converted.zip`
    link.click()
    URL.revokeObjectURL(downloadUrl)
    messageType.value = 'success'
    message.value = '转换成功，已开始下载 ZIP 文件。'
    await loadHistory()
  } catch (error) {
    messageType.value = 'error'
    message.value = error.message
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadHealth(), loadHistory()])
})

onBeforeUnmount(() => {
  clearPreview()
})
</script>
