import type {Session} from '../types';
const SESSION_KEY='maison.session';
export const getSession = ():Session|null => {try {return JSON.parse(sessionStorage.getItem(SESSION_KEY)||'null')}catch{return null}};
export const saveSession = (session:Session|null) => session ? sessionStorage.setItem(SESSION_KEY,JSON.stringify(session)) : sessionStorage.removeItem(SESSION_KEY);
export class ApiError extends Error {constructor(public status:number,message:string){super(message)}}
export async function api<T>(path:string,options:RequestInit={}):Promise<T>{
 const controller=new AbortController();const timeout=setTimeout(()=>controller.abort(),12000);
 try{
  const token=getSession()?.token;
  const response=await fetch(`${import.meta.env.VITE_API_URL||'/api/v1'}${path}`,{...options,signal:controller.signal,headers:{'Content-Type':'application/json',...(token?{Authorization:`Bearer ${token}`} : {}),...options.headers}});
  if(!response.ok){const body=await response.json().catch(()=>({}));if(response.status===401&&token){saveSession(null);window.dispatchEvent(new Event('session-expired'))}throw new ApiError(response.status,body.message||'Le serveur n’a pas pu traiter la demande.')}
  return response.status===204 ? undefined as T : await response.json();
 }catch(e){if(e instanceof ApiError)throw e;throw new ApiError(0,'Connexion au serveur impossible. Vérifiez que le backend Java est démarré.')}finally{clearTimeout(timeout)}
}