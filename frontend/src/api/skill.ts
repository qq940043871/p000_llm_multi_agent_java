import request from './request'

export interface SkillInfo {
  id: string
  name: string
  description: string
  category: string
  author: string
  version: string
  downloads: number
  stars: number
  installed: boolean
  url: string
}

export interface SkillInstallRequest {
  skillId: string
  skillName?: string
}

export interface SkillSystemStatus {
  skillRegistryEnabled: boolean
  skillRegistryType: string
  skillCount: number
  skillNames: string[]
  skillsHookEnabled: boolean
  autoReloadEnabled: boolean
  hookSkillCount: number
  toolBindingsEnabled: boolean
  skillsWithTools: string[]
  totalToolsBound: number
  skillToolCounts: Record<string, number>
}

export const skillApi = {
  search(params: { keyword?: string; category?: string; page?: number; size?: number }) {
    return request.get<unknown, SkillInfo[]>('/skill-store/skills', { params })
  },

  getDetail(skillId: string) {
    return request.get<unknown, SkillInfo>(`/skill-store/skills/${skillId}`)
  },

  install(data: SkillInstallRequest) {
    return request.post<unknown, null>('/skill-store/skills/install', data)
  },

  uninstall(skillId: string) {
    return request.delete<unknown, null>(`/skill-store/skills/${skillId}`)
  },

  getInstalled() {
    return request.get<unknown, Set<string>>('/skill-store/skills/installed')
  },

  getCategories() {
    return request.get<unknown, string[]>('/skill-store/categories')
  },

  getSkillSystemStatus() {
    return request.get<unknown, SkillSystemStatus>('/skill-management/status')
  },
}
