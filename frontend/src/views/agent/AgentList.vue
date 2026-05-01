<template>
  <div>
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">智能体管理</h2>
        <span class="page-count">共 {{ data?.total || 0 }} 个智能体</span>
      </div>
      <div class="header-right">
        <a-input-search
          v-model:value="keyword"
          placeholder="搜索智能体名称/描述"
          style="width: 260px"
          @search="handleSearch"
          allow-clear
        />
        <a-button type="primary" @click="router.push('/agents/create')">
          <template #icon><PlusOutlined /></template>
          创建智能体
        </a-button>
      </div>
    </div>

    <a-spin :spinning="loading">
      <div class="card-grid" v-if="data?.records?.length">
        <AgentCard
          v-for="agent in data.records"
          :key="agent.id"
          :agent="agent"
          @debug="(a: any) => router.push(`/agents/${a.id}/debug`)"
          @edit="(a: any) => router.push(`/agents/${a.id}/edit`)"
          @copy="(a: any) => handleCopy(a.id)"
          @toggle="(a: any) => handleToggle(a.id)"
          @delete="(a: any) => handleDelete(a.id)"
        />
      </div>
      <a-empty v-else-if="!loading" description="暂无智能体，点击创建你的第一个智能体" class="empty-block">
        <a-button type="primary" @click="router.push('/agents/create')">创建智能体</a-button>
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
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { PlusOutlined } from '@ant-design/icons-vue'
import { useRequest } from 'vue-request'
import { agentApi } from '@/api/agent'
import AgentCard from '@/components/AgentCard.vue'

const router = useRouter()
const keyword = ref('')
const page = ref(0)
const pageSize = ref(12)
const current = ref(1)

const { data, loading, run: fetchList } = useRequest(
  () => agentApi.list({ page: page.value, size: pageSize.value, keyword: keyword.value }),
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

const handleCopy = async (id: number) => {
  await agentApi.copy(id)
  message.success('复制成功')
  fetchList()
}

const handleDelete = async (id: number) => {
  await agentApi.delete(id)
  message.success('删除成功')
  fetchList()
}

const handleToggle = async (id: number) => {
  await agentApi.toggleStatus(id)
  message.success('状态已更新')
  fetchList()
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
  background: linear-gradient(180deg, var(--color-primary-500) 0%, var(--color-accent-500) 100%);
  border-radius: 2px;
  box-shadow: 0 0 8px rgba(0, 240, 255, 0.4);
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

  .header-right :deep(.ant-input-search) {
    flex: 1;
  }
}
</style>
