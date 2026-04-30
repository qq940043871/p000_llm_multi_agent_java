import request from './request'
import type { Agent, AgentForm, PageResult, ChatMessage } from './types'

export const agentApi = {
  list(params: { page?: number; size?: number; keyword?: string }) {
    return request.get<unknown, PageResult<Agent>>('/v1/agents', { params })
  },

  getById(id: number) {
    return request.get<unknown, Agent>(`/v1/agents/${id}`)
  },

  create(data: AgentForm) {
    return request.post<unknown, Agent>('/v1/agents', data)
  },

  update(id: number, data: AgentForm) {
    return request.put<unknown, Agent>(`/v1/agents/${id}`, data)
  },

  copy(id: number) {
    return request.post<unknown, Agent>(`/v1/agents/${id}/copy`)
  },

  delete(id: number) {
    return request.delete(`/v1/agents/${id}`)
  },

  toggleStatus(id: number) {
    return request.post(`/v1/agents/${id}/toggle-status`)
  },

  run(id: number, input: string, threadId?: string) {
    return request.post<unknown, any>(`/v1/agents/${id}/run`, null, {
      params: { input, threadId },
    })
  },

  getChatHistory(threadId: string) {
    return request.get<unknown, ChatMessage[]>(`/v1/agents/chat-history/${threadId}`)
  },
}
