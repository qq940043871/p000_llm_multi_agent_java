import request from './request'
import type { Tool, ToolForm, PageResult } from './types'

export const toolApi = {
  list(params: { page?: number; size?: number; keyword?: string }) {
    return request.get<unknown, PageResult<Tool>>('/v1/tools', { params })
  },

  listBuiltin() {
    return request.get<unknown, Tool[]>('/v1/tools/builtin')
  },

  getById(id: number) {
    return request.get<unknown, Tool>(`/v1/tools/${id}`)
  },

  create(data: ToolForm) {
    return request.post<unknown, Tool>('/v1/tools', data)
  },

  update(id: number, data: ToolForm) {
    return request.put<unknown, Tool>(`/v1/tools/${id}`, data)
  },

  delete(id: number) {
    return request.delete(`/v1/tools/${id}`)
  },

  test(data: { toolId?: number; functionName?: string; parameters?: string }) {
    return request.post<unknown, any>('/v1/tools/test', data)
  },
}
