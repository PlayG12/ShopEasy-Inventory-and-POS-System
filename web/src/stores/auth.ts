import { defineStore } from 'pinia'
import { login as loginApi, fetchMe } from '../api/auth'
import { clearSession, getStoredUser, getToken, setStoredUser, setToken } from '../api/session'
import type { SysUser } from '../api/types'

interface AuthState {
  token: string
  user: SysUser | null
  verified: boolean
  mustChangePassword: boolean
}

export const useAuthStore = defineStore('auth', {
  state: (): AuthState => ({
    token: getToken(),
    user: getStoredUser<SysUser>(),
    verified: false,
    mustChangePassword: false,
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
      this.mustChangePassword = result.mustChangePassword
      this.verified = true
      setToken(result.token)
      setStoredUser(result.user)
    },

    async loadMe() {
      if (!this.token) {
        return null
      }
      const result = await fetchMe()
      this.user = result.user
      this.mustChangePassword = result.mustChangePassword
      this.verified = true
      setStoredUser(result.user)
      return result.user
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
      this.mustChangePassword = false
      clearSession()
    },
  },
})
