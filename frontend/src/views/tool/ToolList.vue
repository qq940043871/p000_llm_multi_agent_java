<template>
  <div>
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">工具箱</h2>
        <span class="page-count">共 {{ data?.total || 0 }} 个工具</span>
      </div>
      <div class="header-right">
        <a-input-search
          v-model:value="keyword"
          placeholder="搜索工具名称/描述"
          style="width: 260px"
          @search="handleSearch"
          allow-clear
        />
        <a-button type="primary" @click="router.push('/tools/create')">
          <template #icon><PlusOutlined /></template>
          创建工具
        </a-button>
      </div>
    </div>

    <a-spin :spinning="loading">
      <div class="card-grid" v-if="data?.records?.length">
        <ToolCard
          v-for="tool in data.records"
          :key="tool.id"
          :tool="tool"
          @test="(t: any) => showTestModal(t)"
          @edit="(t: any) => router.push(`/tools/${t.id}/edit`)"
          @delete="(t: any) => handleDelete(t.id)"
        />
      </div>
      <a-empty v-else-if="!loading" description="暂无工具，创建你的第一个工具" class="empty-block">
        <a-button type="primary" @click="router.push('/tools/create')">创建工具</a-button>
      </a-empty>
    </a-spin>

    <div class="pagination-wrapper" v-if="(data?.total || 0) > pageSize">
      <a-pagination
        v-model:current="current"
        :page-size="pageSize"
        :total="data?.total || 0"
        show-size-changer
        :show-total="(total: number) => `共 ${total} 条`"
        @change="handlePageChange"
        @showSizeChange="handleSizeChange"
      />
    </div>

    <a-modal v-model:open="testModalVisible" title="工具测试" width="700px" :footer="null">
      <a-form :label-col="{ span: 6 }" :wrapper-col="{ span: 16 }">
        <a-form-item label="工具名称">{{ testTool?.name }}</a-form-item>
        <a-form-item label="函数名">{{ testTool?.functionName }}</a-form-item>
        <a-form-item label="入参">
          <a-textarea v-model:value="testParams" :rows="5" placeholder="JSON格式入参" />
        </a-form-item>
        <a-form-item :wrapper-col="{ offset: 6, span: 16 }">
          <a-button type="primary" :loading="testing" @click="handleTest">执行测试</a-button>
        </a-form-item>
        <a-form-item v-if="testResult" label="返回结果">
          <pre class="test-result">{{ formatJson(JSON.stringify(testResult)) }}</pre>
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { PlusOutlined } from '@ant-design/icons-vue'
import { useRequest } from 'vue-request'
import { toolApi } from '@/api/tool'
import type { Tool } from '@/api/types'
import ToolCard from '@/components/ToolCard.vue'

const router = useRouter()
const keyword = ref('')
const page = ref(0)
const pageSize = ref(12)
const current = ref(1)
const testModalVisible = ref(false)
const testTool = ref<Tool | null>(null)
const testParams = ref('')
const testResult = ref<any>(null)
const testing = ref(false)

const { data, loading, run: fetchList } = useRequest(
  () => toolApi.list({ page: page.value, size: pageSize.value, keyword: keyword.value }),
  { manual: false },
)

const handleSearch = () => {
  page.value = 0
  current.value = 1
  fetchList()
}

const handlePageChange = (p: number) => {
  page.value = p - 1
  fetchList()
}

const handleSizeChange = (_: number, size: number) => {
  pageSize.value = size
  page.value = 0
  current.value = 1
  fetchList()
}

const handleDelete = async (id: number) => {
  await toolApi.delete(id)
  message.success('删除成功')
  fetchList()
}

const showTestModal = (tool: Tool) => {
  testTool.value = tool
  testParams.value = tool.inputSchema ? JSON.stringify(JSON.parse(tool.inputSchema), null, 2) : '{}'
  testResult.value = null
  testModalVisible.value = true
}

const handleTest = async () => {
  if (!testTool.value) return
  testing.value = true
  try {
    testResult.value = await toolApi.test({ toolId: testTool.value.id, parameters: testParams.value })
  } finally {
    testing.value = false
  }
}

const formatJson = (str: string) => {
  try { return JSON.stringify(JSON.parse(str), null, 2) } catch { return str }
}
</script>

<style scoped>
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-6);
  flex-wrap: wrap;
  gap: var(--space-4);
}

.header-left {
  display: flex;
  align-items: baseline;
  gap: var(--space-3);
}

.page-title {
  font-size: var(--text-2xl);
  font-weight: var(--font-bold);
  color: var(--color-gray-800);
  margin: 0;
  position: relative;
  padding-left: 14px;
}

.page-title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 4px;
  height: 22px;
  background: linear-gradient(180deg, var(--color-accent-500) 0%, var(--color-primary-500) 100%);
  border-radius: 2px;
  box-shadow: 0 0 8px rgba(217, 70, 239, 0.4);
}

.page-count {
  font-size: var(--text-sm);
  color: var(--color-gray-500);
}

.header-right {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.header-right :deep(.ant-input-search .ant-input) {
  border-radius: var(--radius-md);
  height: 36px;
  background: rgba(17, 26, 51, 0.6) !important;
  border-color: var(--color-gray-300) !important;
  color: var(--color-gray-800) !important;
}

.header-right :deep(.ant-input-search .ant-input:focus) {
  border-color: var(--color-primary-500) !important;
  box-shadow: 0 0 0 3px rgba(0, 240, 255, 0.12), var(--glow-cyan) !important;
}

.header-right :deep(.ant-input-search .ant-input::placeholder) {
  color: var(--color-gray-500) !important;
}

.header-right :deep(.ant-input-search .ant-input-search-button) {
  background: var(--color-primary-500) !important;
  border-color: var(--color-primary-500) !important;
  box-shadow: 0 0 12px rgba(0, 240, 255, 0.3) !important;
}

.header-right :deep(.ant-input-search .ant-input-search-button:hover) {
  background: var(--color-primary-400) !important;
  box-shadow: 0 0 16px rgba(0, 240, 255, 0.5) !important;
}

.card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: var(--space-5);
}

.empty-block {
  padding: var(--space-16) 0;
}

.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: var(--space-8);
  padding-bottom: var(--space-4);
}

.test-result {
  font-size: var(--text-sm);
  font-family: var(--font-mono);
  max-height: 300px;
  overflow: auto;
  background: rgba(0, 0, 0, 0.3);
  padding: var(--space-4);
  border-radius: var(--radius-md);
  border: 1px solid var(--card-border);
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--color-gray-600);
  line-height: 1.6;
  margin-top: var(--space-3);
}

/* 弹窗赛博朋克风格 */
::deep(.ant-modal .ant-modal-content) {
  background: var(--card-bg) !important;
  backdrop-filter: blur(var(--glass-blur)) !important;
  border: 1px solid var(--card-border) !important;
  border-radius: var(--radius-lg) !important;
  box-shadow: 0 0 30px rgba(0, 240, 255, 0.15) !important;
}

::deep(.ant-modal .ant-modal-header) {
  background: transparent !important;
  border-bottom: 1px solid rgba(0, 240, 255, 0.1) !important;
}

::deep(.ant-modal .ant-modal-title) {
  color: var(--color-gray-800) !important;
  font-weight: var(--font-bold) !important;
}

::deep(.ant-modal .ant-modal-close) {
  color: var(--color-gray-500) !important;
}

::deep(.ant-modal .ant-modal-close:hover) {
  color: var(--color-primary-500) !important;
}

::deep(.ant-modal .ant-modal-footer .ant-btn-primary) {
  background: var(--color-primary-500) !important;
  border-color: var(--color-primary-500) !important;
  box-shadow: 0 0 12px rgba(0, 240, 255, 0.3) !important;
}

@media (max-width: 768px) {
  .card-grid {
    grid-template-columns: 1fr;
  }

  .page-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .header-right {
    width: 100%;
  }
}
</style>
