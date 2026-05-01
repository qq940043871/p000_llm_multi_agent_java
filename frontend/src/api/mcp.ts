import request from './request'
import type { McpConfig, McpConfigForm, PageResult } from './types'

export const mcpApi = {
  list(params: { page?: number; size?: number }) {
    return request.get<unknown, PageResult<McpConfig>>('/v1/model-configs', { params })
  },

  getById(id: number) {
    return request.get<unknown, McpConfig>(`/v1/model-configs/${id}`)
  },

  create(data: McpConfigForm) {
    return request.post<unknown, McpConfig>('/v1/model-configs', data)
  },

  update(id: number, data: McpConfigForm) {
    return request.put<unknown, McpConfig>(`/v1/model-configs/${id}`, data)
  },

  delete(id: number) {
    return request.delete(`/v1/model-configs/${id}`)
  },

  toggleEnabled(id: number) {
    return request.post(`/v1/model-configs/${id}/toggle-enabled`)
  },
}
