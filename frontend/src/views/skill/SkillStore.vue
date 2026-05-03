<template>
  <div>
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">技能商店</h2>
        <span class="page-count">来自 SkillHub 的精选 AI 技能</span>
      </div>
      <div class="header-right">
        <a-select
          v-model:value="selectedCategory"
          placeholder="选择分类"
          style="width: 160px"
          allow-clear
          @change="handleSearch"
        >
          <a-select-option v-for="cat in categories" :key="cat" :value="cat">
            {{ cat }}
          </a-select-option>
        </a-select>
        <a-input-search
          v-model:value="keyword"
          placeholder="搜索技能名称/描述"
          style="width: 260px"
          @search="handleSearch"
          allow-clear
        />
      </div>
    </div>

    <a-spin :spinning="loading">
      <div class="card-grid" v-if="skills.length">
        <div v-for="skill in skills" :key="skill.id" class="skill-card">
          <div class="skill-card-header">
            <div class="skill-icon">{{ skill.name.charAt(0).toUpperCase() }}</div>
            <div class="skill-meta">
              <h3 class="skill-name">{{ skill.name }}</h3>
              <span class="skill-category">{{ skill.category }}</span>
            </div>
            <a-tag v-if="skill.installed" color="success">已安装</a-tag>
          </div>
          <p class="skill-description">{{ skill.description }}</p>
          <div class="skill-card-footer">
            <div class="skill-stats">
              <span class="stat-item">
                <DownloadOutlined />
                {{ formatNumber(skill.downloads) }}
              </span>
              <span class="stat-item">
                <StarOutlined />
                {{ formatNumber(skill.stars) }}
              </span>
              <span class="stat-item">
                <UserOutlined />
                {{ skill.author }}
              </span>
            </div>
            <div class="skill-actions">
              <a-button
                v-if="!skill.installed"
                type="primary"
                size="small"
                :loading="installing[skill.id]"
                @click="handleInstall(skill)"
              >
                <template #icon><DownloadOutlined /></template>
                安装
              </a-button>
              <a-popconfirm
                v-else
                title="确定要卸载此技能吗？"
                ok-text="确定"
                cancel-text="取消"
                @confirm="handleUninstall(skill.id)"
              >
                <a-button
                  danger
                  size="small"
                  :loading="uninstalling[skill.id]"
                >
                  <template #icon><DeleteOutlined /></template>
                  卸载
                </a-button>
              </a-popconfirm>
              <a-button
            size="small"
            @click="window.open(skill.url, '_blank')"
          >
            <template #icon><ApiOutlined /></template>
            详情
          </a-button>
            </div>
          </div>
        </div>
      </div>
      <a-empty v-else-if="!loading" description="暂无技能" class="empty-block" />
    </a-spin>

    <div class="pagination-wrapper" v-if="skills.length > 0">
      <a-pagination
        v-model:current="current"
        :page-size="pageSize"
        :total="total"
        show-size-changer
        :show-total="(total: number) => `共 ${total} 条`"
        @change="handlePageChange"
        @showSizeChange="handleSizeChange"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import {
  DownloadOutlined,
  StarOutlined,
  UserOutlined,
  DeleteOutlined,
  ApiOutlined,
} from '@ant-design/icons-vue'
import { useRequest } from 'vue-request'
import { skillApi, type SkillInfo } from '@/api/skill'

const keyword = ref('')
const selectedCategory = ref<string | undefined>(undefined)
const categories = ref<string[]>([])
const skills = ref<SkillInfo[]>([])
const total = ref(20)
const current = ref(1)
const pageSize = ref(12)
const installing = ref<Record<string, boolean>>({})
const uninstalling = ref<Record<string, boolean>>({})
const loading = ref(false)

const { run: fetchCategories } = useRequest(
  () => skillApi.getCategories(),
  {
    manual: true,
    onSuccess(data) {
      categories.value = data
    },
  },
)

const fetchSkills = async () => {
  loading.value = true
  try {
    const data = await skillApi.search({
      keyword: keyword.value,
      category: selectedCategory.value,
      page: current.value,
      size: pageSize.value,
    })
    skills.value = data
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  current.value = 1
  fetchSkills()
}

const handlePageChange = (p: number) => {
  fetchSkills()
}

const handleSizeChange = (_: number, size: number) => {
  pageSize.value = size
  current.value = 1
  fetchSkills()
}

const handleInstall = async (skill: SkillInfo) => {
  installing.value[skill.id] = true
  try {
    await skillApi.install({
      skillId: skill.id,
      skillName: skill.name,
    })
    message.success('技能安装成功')
    fetchSkills()
  } catch (e: any) {
    message.error(e.message || '安装失败')
  } finally {
    installing.value[skill.id] = false
  }
}

const handleUninstall = async (skillId: string) => {
  uninstalling.value[skillId] = true
  try {
    await skillApi.uninstall(skillId)
    message.success('技能卸载成功')
    fetchSkills()
  } catch (e: any) {
    message.error(e.message || '卸载失败')
  } finally {
    uninstalling.value[skillId] = false
  }
}

const formatNumber = (num: number) => {
  if (num >= 1000000) {
    return (num / 1000000).toFixed(1) + 'M'
  } else if (num >= 1000) {
    return (num / 1000).toFixed(1) + 'K'
  }
  return num.toString()
}

onMounted(() => {
  fetchCategories()
  fetchSkills()
})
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

.header-right :deep(.ant-input-search .ant-input),
.header-right :deep(.ant-select-selector) {
  border-radius: var(--radius-md);
  height: 36px !important;
  background: rgba(17, 26, 51, 0.6) !important;
  border-color: var(--color-gray-300) !important;
  color: var(--color-gray-800) !important;
}

.header-right :deep(.ant-input-search .ant-input:focus),
.header-right :deep(.ant-select-focused .ant-select-selector) {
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
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: var(--space-5);
}

.skill-card {
  background: rgba(17, 26, 51, 0.6);
  border: 1px solid rgba(0, 240, 255, 0.1);
  border-radius: var(--radius-lg);
  padding: var(--space-5);
  transition: all var(--duration-fast);
}

.skill-card:hover {
  border-color: rgba(0, 240, 255, 0.3);
  box-shadow: 0 0 20px rgba(0, 240, 255, 0.15);
  transform: translateY(-2px);
}

.skill-card-header {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  margin-bottom: var(--space-4);
}

.skill-icon {
  width: 48px;
  height: 48px;
  border-radius: var(--radius-md);
  background: linear-gradient(135deg, var(--color-primary-500) 0%, var(--color-accent-500) 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--text-xl);
  font-weight: var(--font-bold);
  color: #060b18;
  flex-shrink: 0;
  box-shadow: 0 0 12px rgba(0, 240, 255, 0.3);
}

.skill-meta {
  flex: 1;
  min-width: 0;
}

.skill-name {
  margin: 0;
  font-size: var(--text-lg);
  font-weight: var(--font-semibold);
  color: var(--color-gray-800);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.skill-category {
  display: inline-block;
  margin-top: var(--space-1);
  font-size: var(--text-xs);
  color: var(--color-primary-400);
  background: rgba(0, 240, 255, 0.1);
  padding: 2px 8px;
  border-radius: var(--radius-sm);
}

.skill-description {
  color: var(--color-gray-600);
  font-size: var(--text-sm);
  line-height: 1.6;
  margin-bottom: var(--space-4);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.skill-card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-3);
}

.skill-stats {
  display: flex;
  gap: var(--space-4);
  font-size: var(--text-xs);
  color: var(--color-gray-500);
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 4px;
}

.skill-actions {
  display: flex;
  gap: var(--space-2);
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
    flex-wrap: wrap;
  }

  .header-right :deep(.ant-input-search),
  .header-right :deep(.ant-select) {
    flex: 1;
    min-width: 200px;
  }

  .skill-card-footer {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
