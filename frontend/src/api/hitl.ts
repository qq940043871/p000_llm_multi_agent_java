import request from './request'

export const hitlApi = {
  listPending: () => request.get('/v1/hitl/pending'),
  getPending: (threadId: string) => request.get(`/v1/hitl/pending/${threadId}`),
  approve: (data: { workspaceId: number; threadId: string; decision: string; toolName?: string; editedArguments?: string; rejectReason?: string }) =>
    request.post('/v1/hitl/approve', data),
}
