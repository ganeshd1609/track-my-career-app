import { describe, expect, mock, test } from 'bun:test'
import type { SupabaseClient } from '@supabase/supabase-js'
import { completeCallback } from '../src/lib/authCallback'

function fixture() {
  const result = { data: { session: { user: { id: 'test-user' } } }, error: null }
  const exchangeCodeForSession = mock(async () => result)
  const verifyOtp = mock(async () => result)
  return { exchangeCodeForSession, verifyOtp, auth: { exchangeCodeForSession, verifyOtp } as unknown as SupabaseClient['auth'] }
}
const callback = (query: string) => new URL(`https://example.test/auth/callback${query}`)

describe('authentication callback', () => {
  test('exchanges an authorization code and returns the authenticated session', async () => {
    const { auth, exchangeCodeForSession } = fixture()
    expect((await completeCallback(callback('?code=example&sb_flow_id=flow'), auth)).user.id).toBe('test-user')
    expect(exchangeCodeForSession).toHaveBeenCalledWith('example', { flowId: 'flow' })
  })
  test('passes recovery token hashes to email verification', async () => {
    const { auth, verifyOtp } = fixture()
    await completeCallback(callback('?token_hash=example&type=recovery'), auth)
    expect(verifyOtp).toHaveBeenCalledWith({ token_hash: 'example', type: 'recovery' })
  })
  test.each(['?code=example#error=access_denied', '', '?type=recovery', '?code=a&token_hash=b', '?token_hash=x&type=other'])('rejects invalid callback %s without accepting an existing session', async query => {
    const { auth, exchangeCodeForSession, verifyOtp } = fixture()
    await expect(completeCallback(callback(query), auth)).rejects.toThrow()
    expect(exchangeCodeForSession).not.toHaveBeenCalled()
    expect(verifyOtp).not.toHaveBeenCalled()
  })
})
