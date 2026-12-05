import {createContext,useContext,useState,useCallback,useEffect,useMemo,useRef,type ReactNode} from 'react';
import {useQuery,useQueryClient} from '@tanstack/react-query';
import {toast} from 'sonner';
import {api,ApiError,getSession,saveSession} from './api';
import {loadDemo} from './demo';
import {deriveHotelData,applyServerMutation} from './dashboard';
import {useHotelDate} from './use-hotel-date';
import {available,nights,roomBookings} from './domain';
import type {HotelData,Session,Resource,Room,RoomType,Customer,Reservation,Role} from '../types';
interface Store {data:HotelData|undefined;loading:boolean;error:Error|null;demo:boolean;session:Session|null;hotelDate:string;enterDemo:(role?:Role)=>void;login:(email:string,password:string)=>Promise<void>;logout:()=>Promise<void>;refresh:()=>Promise<void>;mutate:(resource:Resource,body:Record<string,unknown>,id?:number,action?:string)=>Promise<unknown>;getAvailable:(start:string,end:string)=>Promise<Room[]>;canAdmin:boolean}
const Context=createContext<Store|null>(null);
export function HotelProvider({children}:{children:ReactNode}){
 const [demo,setDemo]=useState(sessionStorage.getItem('maison.mode')==='demo');const [demoRole,setDemoRole]=useState<Role>(sessionStorage.getItem('maison.demoRole')==='RECEPTIONIST'?'RECEPTIONIST':'ADMIN');const [session,setSession]=useState<Session|null>(getSession);const [demoData,setDemoData]=useState(loadDemo);const queryClient=useQueryClient();const demoRef=useRef(demoData);const hotelDate=useHotelDate();
 const query=useQuery({queryKey:['hotel',session?.userId],enabled:!demo&&!!session,queryFn:async()=>{const [rooms,types,customers,reservations]=await Promise.all([api<Room[]>('/rooms'),api<RoomType[]>('/room-types'),api<Customer[]>('/customers'),api<Reservation[]>('/reservations')]);return deriveHotelData({rooms,types,customers,reservations})},retry:1,refetchInterval:60000});
 useEffect(()=>{const handler=()=>{setSession(null);queryClient.clear()};window.addEventListener("session-expired",handler);return()=>window.removeEventListener("session-expired",handler)},[queryClient]);
 const login=async(email:string,password:string)=>{const s=await api<Session>('/auth/login',{method:'POST',body:JSON.stringify({email,password})});saveSession(s);setSession(s);setDemo(false);sessionStorage.removeItem('maison.mode')};
 const logout=async()=>{if(!demo)await api('/auth/logout',{method:'POST'});saveSession(null);setSession(null);setDemo(false);sessionStorage.removeItem('maison.mode');sessionStorage.removeItem('maison.demoRole');queryClient.clear()};
 const refresh=useCallback(async()=>{await queryClient.invalidateQueries({queryKey:['hotel']})},[queryClient]);
 const mutate=async(resource:Resource,body:Record<string,unknown>,id?:number,action?:string)=>{
  if(!demo){try{if(resource==='reservations'&&id&&!action){const current=await api<Reservation[]>('/reservations');const old=current.find(r=>r.id===id);if(old&&old.rooms.some(room=>roomBookings(room.roomId,current.filter(r=>r.id!==id),String(body.checkInDate),String(body.checkOutDate)).length))throw new ApiError(409,'Une chambre est déjà réservée sur ces dates.')}const result=await api(`/${resource}${id?`/${id}`:''}${action&&action!=='disable'?`/${action}`:''}`,{method:action==='disable'?'DELETE':action?'POST':id?'PUT':'POST',body:action?undefined:JSON.stringify(body)});queryClient.setQueryData<HotelData>(['hotel',session?.userId],current=>current?applyServerMutation(current,resource,result,id,action):current);await refresh();toast.success('Modification enregistrée');return result}catch(e){if(e instanceof ApiError&&e.status===409)throw new ApiError(409,'Cette chambre n’est plus disponible ou une donnée existe déjà. Actualisez les disponibilités puis réessayez.');throw e}}
  if(demoRole!=='ADMIN'&&['rooms','room-types'].includes(resource))throw new ApiError(403,'Cette action est réservée aux administrateurs.');
  const next=structuredClone(demoRef.current);const key=({rooms:'rooms','room-types':'types',customers:'customers',reservations:'reservations'} as const)[resource];const list=next[key] as unknown as Record<string,unknown>[];const index=list.findIndex(x=>x.id===id);let item:Record<string,unknown>={...body,id:id||Math.max(0,...list.map(x=>Number(x.id)))+1};
  if(resource==='reservations'){
   const old=next.reservations.find(r=>r.id===id);
   if(action&&old){const target=action==='check-in'?'CHECKED_IN':action==='check-out'?'CHECKED_OUT':'CANCELLED';if((target==='CHECKED_IN'&&old.status!=='CONFIRMED')||(target==='CHECKED_OUT'&&old.status!=='CHECKED_IN')||(target==='CANCELLED'&&!['PENDING','CONFIRMED'].includes(old.status)))throw new Error('Cette transition n’est pas autorisée.');old.status=target;if(action==='check-out')next.rooms.forEach(r=>{if(old.rooms.some(x=>x.roomId===r.id))r.housekeepingStatus='DIRTY'})}
   else {
    const start=String(body.checkInDate),end=String(body.checkOutDate);const ids=old?old.rooms.map(x=>x.roomId):body.roomIds as number[];
    if(ids.some(roomId=>roomBookings(roomId,next.reservations.filter(r=>r.id!==id),start,end).length))throw new ApiError(409,'Une chambre est déjà réservée sur ces dates. Choisissez une autre période.');
    const c=next.customers.find(c=>c.id===Number(body.customerId||old?.customerId));const selected=next.rooms.filter(r=>ids.includes(r.id));
    item={...old,...item,reference:old?.reference||`RES-DEMO${item.id}`,customerFirstName:c?.firstName,customerLastName:c?.lastName,customerId:c?.id,status:old?.status||'CONFIRMED',createdAt:old?.createdAt||new Date().toISOString(),rooms:old?.rooms||selected.map(r=>({roomId:r.id,roomNumber:r.number,nightlyRate:r.basePrice})),totalAmount:nights(start,end)*(old?old.rooms.reduce((a,r)=>a+r.nightlyRate,0):selected.reduce((a,r)=>a+r.basePrice,0))};
    if(index>=0)list[index]=item;else list.push(item);
   }
  }else{
   if(resource==='rooms'){const rt=next.types.find(t=>t.id===Number(body.roomTypeId));if(next.rooms.some(r=>r.number===body.number&&r.id!==id))throw new Error('Ce numéro de chambre existe déjà.');item={...next.rooms[index],enabled:true,housekeepingStatus:'CLEAN',...item,roomTypeName:rt?.name,basePrice:rt?.basePrice};if(action==='disable')item.enabled=false}
   if(index>=0)list[index]=item;else list.push(item);
  }
  const updated=deriveHotelData(next,hotelDate);
  sessionStorage.setItem('maison.demo',JSON.stringify(updated));demoRef.current=updated;setDemoData(updated);toast.success('Modification enregistrée dans la démonstration');return item;
 };
 const source=demo?demoData:query.data;const data=useMemo(()=>source?deriveHotelData(source,hotelDate):undefined,[source,hotelDate]);
 return <Context.Provider value={{data,hotelDate,loading:query.isLoading,error:query.error,demo,session,enterDemo:(role='ADMIN')=>{setDemoRole(role);sessionStorage.setItem('maison.demoRole',role);setDemo(true);sessionStorage.setItem('maison.mode','demo')},login,logout,refresh,mutate,getAvailable:async(start,end)=>demo?available(demoRef.current.rooms,demoRef.current.reservations,start,end):api<Room[]>(`/rooms/availability?checkIn=${start}&checkOut=${end}`),canAdmin:demo?demoRole==='ADMIN':session?.role==='ADMIN'}}>{children}</Context.Provider>;
}
export function useHotel(){const context=useContext(Context);if(!context)throw new Error('HotelProvider requis');return context}