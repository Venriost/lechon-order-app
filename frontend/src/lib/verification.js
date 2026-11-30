import { api } from './api'

// 404 means the customer has not submitted an ID yet. That is a normal state, not an error.
export const fetchMyVerification = () =>
  api.get('/api/identity-verifications/me').catch((e) => {
    if (e.status === 404) return { current: null, history: [] }
    throw e
  })
