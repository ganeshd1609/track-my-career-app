import { afterEach, expect, mock, spyOn, test } from 'bun:test'

let token: string | null = null
mock.module('../src/lib/auth', () => ({
  supabase: { auth: { getSession: async () => ({ data: { session: token ? { access_token: token } : null } }) } },
}))
const { listCompanies } = await import('../src/lib/api')

afterEach(() => { token = null; mock.restore() })

test('private requests never reach the backend without a session', async () => {
  const fetch = spyOn(globalThis, 'fetch').mockResolvedValue(Response.json([]))
  await expect(listCompanies()).rejects.toMatchObject({ status: 401 })
  expect(fetch).not.toHaveBeenCalled()
})

test('each request uses the current bearer after a token refresh', async () => {
  const headers: (string | null)[] = []
  spyOn(globalThis, 'fetch').mockImplementation(async (_url, init) => {
    headers.push(new Headers(init?.headers).get('Authorization'))
    return Response.json([])
  })
  token = 'first'; await listCompanies()
  token = 'refreshed'; await listCompanies()
  expect(headers).toEqual(['Bearer first', 'Bearer refreshed'])
})
