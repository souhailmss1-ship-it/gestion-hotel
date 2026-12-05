import type {HotelData, Reservation, ReservationStatus} from '../types';
import {today,dateAfter} from './domain';
import {deriveHotelData} from './dashboard';
export function createDemo():HotelData {
 const types=[{id:1,name:'Classique',description:'Un cocon lumineux, pensé pour le repos.',capacity:2,basePrice:180,enabled:true},{id:2,name:'Supérieure',description:'De beaux volumes, ouverts sur le jardin.',capacity:3,basePrice:280,enabled:true},{id:3,name:'Suite Jardin',description:'Un séjour à part, une terrasse privée.',capacity:4,basePrice:450,enabled:true}];
 const rooms=Array.from({length:24},(_,i)=>{const type=types[i%3];return {id:i+1,number:`${Math.floor(i/8)+1}0${i%8+1}`,floor:Math.floor(i/8)+1,roomTypeId:type.id,roomTypeName:type.name,basePrice:type.basePrice,housekeepingStatus:(i===22?'MAINTENANCE':i>19?'DIRTY':'CLEAN') as 'CLEAN'|'DIRTY'|'MAINTENANCE',enabled:true}});
 const names=[['Amira','Ben Salem'],['Thomas','Laurent'],['Lina','Trabelsi'],['Sarah','Martin'],['Youssef','Mansour'],['Emma','Dubois'],['Sami','Ben Ali'],['Camille','Petit'],['Nour','Haddad'],['Lucas','Bernard'],['Inès','Moreau'],['Mehdi','Jaziri'],['Alice','Roux'],['Adam','Chebbi'],['Jade','Simon'],['Omar','Ayari']];
 const customers=names.map(([firstName,lastName],i)=>({id:i+1,firstName,lastName,email:`client${i+1}@example.com`,phone:`+216 20 000 ${String(i+1).padStart(3,'0')}`}));
 const reservations:Reservation[]=customers.map((c,i)=>{const room=rooms[i];const start=i<9?dateAfter(today(),-2-i%3):i<13?today():dateAfter(today(),2);const end=i<3?today():dateAfter(start,4+i%3);return {id:i+1,reference:`RES-DEMO${String(i+1).padStart(4,'0')}`,customerId:c.id,customerFirstName:c.firstName,customerLastName:c.lastName,checkInDate:start,checkOutDate:end,status:(i<9?'CHECKED_IN':'CONFIRMED') as ReservationStatus,adults:2,children:0,totalAmount:room.basePrice*(4+i%3),notes:'',rooms:[{roomId:room.id,roomNumber:room.number,nightlyRate:room.basePrice}]}});
 return deriveHotelData({rooms,types,customers,reservations});
}
export const loadDemo=():HotelData=>{try{return JSON.parse(sessionStorage.getItem('maison.demo')||'null')||createDemo()}catch{return createDemo()}};
