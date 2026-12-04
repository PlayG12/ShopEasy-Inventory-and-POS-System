import { defineStore } from 'pinia'
import { login as loginApi, fetchMe } from '../api/auth'
import { clearSession, getStoredUser, getToken, setStoredUser, setToken } from '../api/session'
import type { SysUser } from '../api/types'

interface AuthState {
  token: string
  user: SysUser | null
  verified: boolean
}

export const useAuthStore = defineStore('auth', {
  state: (): AuthState => ({
    token: getToken(),
    user: getStoredUser<SysUser>(),
    verified: false,
  }),

  getters: {
    isLoggedIn: (state) => Boolean(state.token),
    isAdmin: (state) => state.user?.roleCategory === 'ADMIN',
  },

  actions: {
    async login(username: string, password: string) {
      const result = await loginApi(username, password)
      this.token = result.token
      this.user = result.user
      this.verified = true
      setToken(result.token)
      setStoredUser(result.user)
    },

    async loadMe() {
      if (!this.token) {
        return null
      }
      const user = await fetchMe()
      this.user = user
      this.verified = true
      setStoredUser(user)
      return user
    },

    async ensureSession() {
      if (!this.token) {
        return null
      }
      if (this.verified && this.user) {
        return this.user
      }
      return this.loadMe()
    },

    logout() {
      this.token = ''
      this.user = null
      this.verified = false
      clearSession()
    },
  },
})
