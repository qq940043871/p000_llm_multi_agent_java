<template>
  <div>
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">工作空间</h2>
        <span class="page-count">共 {{ data?.total || 0 }} 个工作空间</span>
      </div>
      <div class="header-right">
        <a-button type="primary" @click="router.push('/workspaces/create')">
          <template #icon><PlusOutlined /></template>
          创建工作空间
        </a-button>
      </div>
    </div>

    <a-spin :spinning="loading">
      <div class="card-grid" v-if="data?.records?.length">
        <WorkspaceCard
          v-for="ws in data.records"
          :key="ws.id"
          :workspace="ws"
          @execute="(w: any) => router.push(`/workspaces/${w.id}/execute`)"
          @edit="(w: any) => router.push(`/workspaces/${w.id}/edit`)"
          @delete="(w: any) => handleDelete(w.id)"
        />
      </div>
      <a-empty v-else-if="!loading" description="暂无工作空间，创建你的第一个协作空间" class="empty-block">
        <a-button type="primary" @click="router.push('/workspaces/create')">创建工作空间</a-button>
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
import { workspaceApi } from '@/api/workspace'
import WorkspaceCard from '@/components/WorkspaceCard.vue'

const router = useRouter()
const page = ref(0)
const pageSize = ref(12)
const current = ref(1)

const { data, loading, run: fetchList } = useRequest(
  () => workspaceApi.list({ page: page.value, size: pageSize.value }),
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

const handleDelete = async (id: number) => {
  await workspaceApi.delete(id)
  message.success('删除成功')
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
  background: linear-gradient(180deg, var(--color-success-500) 0%, var(--color-primary-500) 100%);
  border-radius: 2px;
  box-shadow: 0 0 8px rgba(0, 255, 136, 0.4);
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
