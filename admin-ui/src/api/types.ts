// Short names for the types generated from contracts/openapi.yaml (src/api/schema.d.ts).
// Never define API types by hand: change the contract and run "npm run generate:api".
import type { components } from './schema'

type Schemas = components['schemas']

export type MeResponse = Schemas['MeResponse']
export type Role = Schemas['Role']
export type ErrorCode = Schemas['ErrorCode']
export type Problem = Schemas['Problem']
