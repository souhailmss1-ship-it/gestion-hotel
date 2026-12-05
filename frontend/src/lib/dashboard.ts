import {format,isValid,parseISO} from 'date-fns';
import type {HotelData,Reservation,Resource,Room,Summary} from '../types';
import {available,dateAfter,roomBookings,today} from './domain';

export type RoomState='occupied'|'reserved'|'ready'|'dirty'|'maintenance'|'disabled';
export const roomStateLabels:Record<RoomState,string>={occupied:'Occupée',reserved:'Réservée',ready:'Prête',dirty:'À nettoyer',maintenance:'Maintenance',disabled:'Désactivée'};

export function roomState(room:Room,reservations:Reservation[],day=today()):RoomState{
 if(!room.enabled)return 'disabled';
 if(reservations.some(r=>r.status==='CHECKED_IN'&&r.rooms.some(item=>item.roomId===room.id)))return 'occupied';
 if(room.housekeepingStatus==='MAINTENANCE')return 'maintenance';
 if(room.housekeepingStatus==='DIRTY')return 'dirty';
 return roomBookings(room.id,reservations,day,dateAfter(day,1)).length?'reserved':'ready';
}

export function summarize(rooms:Room[],reservations:Reservation[],day=today()):Summary{
 const enabled=rooms.filter(room=>room.enabled);
 return {
  totalRooms:enabled.length,
  occupiedRooms:enabled.filter(room=>roomState(room,reservations,day)==='occupied').length,
  availableRooms:available(enabled,reservations,day,dateAfter(day,1)).length,
  todayArrivals:reservations.filter(r=>r.checkInDate===day&&r.status==='CONFIRMED').length,
  todayDepartures:reservations.filter(r=>r.checkOutDate===day&&r.status==='CHECKED_IN').length,
  todayReservations:reservations.filter(r=>r.createdAt&&isValid(parseISO(r.createdAt))&&format(parseISO(r.createdAt),'yyyy-MM-dd')===day).length,
 };
}

export function occupancyForecast(rooms:Room[],reservations:Reservation[],day=today()){
 const enabled=rooms.filter(room=>room.enabled);
 return Array.from({length:7},(_,i)=>{
  const date=dateAfter(day,i);
  const booked=enabled.filter(room=>roomBookings(room.id,reservations,date,dateAfter(date,1)).length>0).length;
  return {date,occupied:enabled.length?Math.round(booked/enabled.length*100):0};
 });
}

// Saved snapshots and API responses share records; their dashboard totals are derived.
export function deriveHotelData(records:Pick<HotelData,'rooms'|'reservations'|'customers'|'types'>,day=today()):HotelData{
 const rooms=records.rooms.map(room=>{
  const type=records.types.find(type=>type.id===room.roomTypeId);
  return type?{...room,roomTypeName:type.name,basePrice:type.basePrice}:room;
 });
 const reservations=records.reservations.map(reservation=>{
  const customer=records.customers.find(customer=>customer.id===reservation.customerId);
  return {...reservation,...(customer?{customerFirstName:customer.firstName,customerLastName:customer.lastName}:{}),rooms:reservation.rooms.map(item=>({...item,roomNumber:rooms.find(room=>room.id===item.roomId)?.number||item.roomNumber}))};
 });
 return {...records,rooms,reservations,summary:summarize(rooms,reservations,day)};
}

function upsert<T extends {id:number}>(records:T[],saved:unknown):T[]{
 if(typeof saved!=='object'||saved===null||!('id' in saved)||typeof saved.id!=='number')return records;
 const item=saved as T;
 return records.some(record=>record.id===item.id)?records.map(record=>record.id===item.id?item:record):[...records,item];
}

// Apply a successful server response immediately, then reconcile with the API.
export function applyServerMutation(data:HotelData,resource:Resource,saved:unknown,id?:number,action?:string):HotelData{
 switch(resource){
  case 'rooms':return deriveHotelData({...data,rooms:action==='disable'?data.rooms.map(room=>room.id===id?{...room,enabled:false}:room):upsert(data.rooms,saved)});
  case 'room-types':return deriveHotelData({...data,types:upsert(data.types,saved)});
  case 'customers':return deriveHotelData({...data,customers:upsert(data.customers,saved)});
  case 'reservations':{
   const reservations=upsert(data.reservations,saved);
   const departed=action==='check-out'?reservations.find(r=>r.id===id):undefined;
   const rooms=departed?data.rooms.map(room=>departed.rooms.some(item=>item.roomId===room.id)?{...room,housekeepingStatus:'DIRTY' as const}:room):data.rooms;
   return deriveHotelData({...data,rooms,reservations});
  }
 }
}
