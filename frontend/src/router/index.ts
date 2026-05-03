import { createRouter, createWebHistory } from 'vue-router'
import MainLayout from '@/layouts/MainLayout.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      component: MainLayout,
      redirect: '/dashboard',
      children: [
        {
          path: 'dashboard',
          name: 'Dashboard',
          component: () => import('@/views/dashboard/DashboardPage.vue'),
          meta: { title: '仪表盘' },
        },
        {
          path: 'agents',
          name: 'Agents',
          component: () => import('@/views/agent/AgentList.vue'),
          meta: { title: '智能体管理' },
        },
        {
          path: 'agents/create',
          name: 'AgentCreate',
          component: () => import('@/views/agent/AgentForm.vue'),
          meta: { title: '创建智能体' },
        },
        {
          path: 'agents/:id/edit',
          name: 'AgentEdit',
          component: () => import('@/views/agent/AgentForm.vue'),
          meta: { title: '编辑智能体' },
        },
        {
          path: 'agents/:id/debug',
          name: 'AgentDebug',
          component: () => import('@/views/agent/AgentDebug.vue'),
          meta: { title: '智能体调试' },
        },
        {
          path: 'tools',
          name: 'Tools',
          component: () => import('@/views/tool/ToolList.vue'),
          meta: { title: '工具管理' },
        },
        {
          path: 'tools/create',
          name: 'ToolCreate',
          component: () => import('@/views/tool/ToolForm.vue'),
          meta: { title: '创建工具' },
        },
        {
          path: 'tools/:id/edit',
          name: 'ToolEdit',
          component: () => import('@/views/tool/ToolForm.vue'),
          meta: { title: '编辑工具' },
        },
        {
          path: 'mcp',
          name: 'McpConfigs',
          component: () => import('@/views/mcp/McpConfigList.vue'),
          meta: { title: '模型中心' },
        },
        {
          path: 'workspaces',
          name: 'Workspaces',
          component: () => import('@/views/workspace/WorkspaceList.vue'),
          meta: { title: '工作空间' },
        },
        {
          path: 'workspaces/create',
          name: 'WorkspaceCreate',
          component: () => import('@/views/workspace/WorkspaceForm.vue'),
          meta: { title: '创建工作空间' },
        },
        {
          path: 'workspaces/:id/edit',
          name: 'WorkspaceEdit',
          component: () => import('@/views/workspace/WorkspaceForm.vue'),
          meta: { title: '编辑工作空间' },
        },
        {
          path: 'workspaces/:id/execute',
          name: 'WorkspaceExecute',
          component: () => import('@/views/workspace/WorkspaceExecute.vue'),
          meta: { title: '执行任务' },
        },
        {
          path: 'skill-store',
          name: 'SkillStore',
          component: () => import('@/views/skill/SkillStore.vue'),
          meta: { title: '技能商店' },
        },
        {
          path: 'skill-management',
          name: 'SkillManagement',
          component: () => import('@/views/skill/SkillManagement.vue'),
          meta: { title: '技能管理' },
        },
      ],
    },
  ],
})

export default router
