<template>
  <div>
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">模型中心</h2>
        <span class="page-count">共 {{ data?.total || 0 }} 个模型配置</span>
      </div>
      <div class="header-right">
        <a-button type="primary" @click="showCreateModal">
          <template #icon><PlusOutlined /></template>
          新增配置
        </a-button>
      </div>
    </div>

    <a-spin :spinning="loading">
      <div class="card-grid" v-if="data?.records?.length">
        <ModelCard
          v-for="config in data.records"
          :key="config.id"
          :config="config"
          @edit="(c: any) => showEditModal(c)"
          @delete="(c: any) => handleDelete(c.id)"
          @toggle="(c: any) => handleToggle(c.id)"
        />
      </div>
      <a-empty v-else-if="!loading" description="暂无模型配置" class="empty-block">
        <a-button type="primary" @click="showCreateModal">新增配置</a-button>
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

    <a-modal v-model:open="modalVisible" :title="editingId ? '编辑模型配置' : '新增模型配置'" width="700px" @ok="handleModalSubmit" :confirm-loading="submitting">
      <a-form :model="form" :label-col="{ span: 6 }" :wrapper-col="{ span: 16 }">
        <a-form-item label="名称" :rules="[{ required: true }]"><a-input v-model:value="form.name" /></a-form-item>
        <a-form-item label="描述"><a-textarea v-model:value="form.description" :rows="2" /></a-form-item>
        <a-form-item label="模型方案">
          <a-select v-model:value="form.provider">
            <a-select-option value="VOLCENGINE_CODING_PLAN">火山引擎 CodingPlan</a-select-option>
            <a-select-option value="XIAOMI_CODING_PLAN">小米 CodingPlan</a-select-option>
            <a-select-option value="OPENAI_COMPATIBLE">OpenAI 兼容</a-select-option>
            <a-select-option value="CUSTOM">自定义</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item label="Base URL"><a-input v-model:value="form.baseUrl" placeholder="API基础地址" /></a-form-item>
        <a-form-item label="API Key Ref"><a-input v-model:value="form.apiKeyRef" placeholder="环境变量引用 如 ${VOLCENGINE_API_KEY}" /></a-form-item>
        <a-form-item label="参数配置"><a-textarea v-model:value="form.parameters" :rows="4" placeholder="JSON格式参数配置" /></a-form-item>
        <a-form-item label="限流配置"><a-textarea v-model:value="form.rateLimitConfig" :rows="3" placeholder="JSON格式限流配置" /></a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined } from '@ant-design/icons-vue'
import { useRequest } from 'vue-request'
import { mcpApi } from '@/api/mcp'
import type { McpConfigForm } from '@/api/types'
import ModelCard from '@/components/ModelCard.vue'

const page = ref(0)
const pageSize = ref(12)
const current = ref(1)
const modalVisible = ref(false)
const editingId = ref<number | null>(null)
const submitting = ref(false)

const form = reactive<McpConfigForm>({
  name: '', description: '', provider: 'VOLCENGINE_CODING_PLAN',
  baseUrl: '', apiKeyRef: '', parameters: '', rateLimitConfig: '', enabled: true,
})

const { data, loading, run: fetchList } = useRequest(
  () => mcpApi.list({ page: page.value, size: pageSize.value }),
  { manual: false },
)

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

const handleToggle = async (id: number) => {
  await mcpApi.toggleEnabled(id)
  message.success('状态已更新')
  fetchList()
}

const handleDelete = async (id: number) => {
  await mcpApi.delete(id)
  message.success('删除成功')
  fetchList()
}

const showCreateModal = () => {
  editingId.value = null
  Object.assign(form, { name: '', description: '', provider: 'VOLCENGINE_CODING_PLAN', baseUrl: '', apiKeyRef: '', parameters: '', rateLimitConfig: '' })
  modalVisible.value = true
}

const showEditModal = (record: any) => {
  editingId.value = record.id
  Object.assign(form, { name: record.name, description: record.description, provider: record.provider, baseUrl: record.baseUrl, apiKeyRef: record.apiKeyRef, parameters: record.parameters, rateLimitConfig: record.rateLimitConfig })
  modalVisible.value = true
}

const handleModalSubmit = async () => {
  submitting.value = true
  try {
    if (editingId.value) {
      await mcpApi.update(editingId.value, form)
      message.success('更新成功')
    } else {
      await mcpApi.create(form)
      message.success('创建成功')
    }
    modalVisible.value = false
    fetchList()
  } finally {
    submitting.value = false
  }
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
  background: linear-gradient(180deg, var(--color-neon-orange) 0%, var(--color-warning-500) 100%);
  border-radius: 2px;
  box-shadow: 0 0 8px rgba(255, 107, 43, 0.4);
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
}
</style>
