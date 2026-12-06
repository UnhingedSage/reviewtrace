export type Role='ADMIN'|'REVIEWER'|'VIEWER';
export type User={id:string;email:string;display_name:string};
export type Workspace={id:string;name:string;description:string|null;role:Role};
export type Member={id:string;display_name:string;role:Role};
export type Page<T>={items:T[];total:number};
export type Tx={id:string;external_id:string;account_reference:string;amount:number;currency:string;transaction_type:string;merchant:string;country:string;occurred_at:string};
export type Finding={id:string;transaction_id:string;detection_type:string;severity:string;score:number;explanation:string};
export type Case={id:string;transaction_id:string;title:string;description:string;status:string;priority:string;assigned_to:string|null;version:number;resolution:string|null;resolution_notes:string|null};
export type Comment={id:string;author_id:string;content:string;created_at:string};
export type Event={id:number;actor_id:string;action:string;reason:string|null;occurred_at:string};
export type Batch={id:string;filename:string;total_rows:number;accepted_rows:number;rejected_rows:number;duplicate_rows:number;errors?:{record_number:number;reason:string}[]};
export class ApiError extends Error {constructor(public status:number,message:string){super(message)}}
export async function api<T>(path:string,method='GET',body?:unknown):Promise<T>{
 const headers:Record<string,string>={Accept:'application/json'};
 if(method!=='GET'){const token=await api<{token:string;headerName:string}>('/auth/csrf');headers[token.headerName]=token.token;}
 let payload:BodyInit|undefined;
 if(body instanceof FormData||body instanceof URLSearchParams)payload=body;
 else if(body!==undefined){headers['Content-Type']='application/json';payload=JSON.stringify(body);}
 const r=await fetch('/api/v1'+path,{method,headers,body:payload,credentials:'same-origin'});
 const raw=await r.text();let data:unknown;try{data=raw?JSON.parse(raw):undefined}catch{data=undefined}
 if(!r.ok){const d=data as {message?:string;detail?:string}|undefined;throw new ApiError(r.status,d?.message||d?.detail||`Request failed (${r.status})`)}
 return data as T;
}
export const priorities=['LOW','MEDIUM','HIGH','CRITICAL'];
export const states=['OPEN','ASSIGNED','IN_REVIEW','RESOLVED','CLOSED'];
export const resolutions=['FALSE_POSITIVE','EXPECTED_ACTIVITY','POLICY_VIOLATION','ESCALATED','INCONCLUSIVE'];
export function transitions(state:string):string[]{return ({ASSIGNED:['IN_REVIEW'],IN_REVIEW:['RESOLVED'],RESOLVED:['CLOSED','OPEN'],CLOSED:['OPEN']} as Record<string,string[]>)[state]||[]}
export function query(values:Record<string,string|number>){return '?'+new URLSearchParams(Object.entries(values).filter(([,v])=>v!=='').map(([k,v])=>[k,String(v)])).toString()}
