import {describe,it,expect} from 'vitest';
import type {HotelData,Reservation} from '../types';
import {applyServerMutation,deriveHotelData,occupancyForecast,roomState,summarize} from './dashboard';

const day='2026-12-05';
const records=():HotelData=>deriveHotelData({types:[{id:1,name:'Standard',description:'',capacity:2,basePrice:180,enabled:true}],customers:[{id:1,firstName:'Lina',lastName:'Test',email:'',phone:''}],rooms:[1,2,3].map(id=>({id,number:`10${id}`,floor:1,roomTypeId:1,roomTypeName:'Standard',basePrice:180,housekeepingStatus:'CLEAN',enabled:true})),reservations:[]},day);
const booking=(overrides:Partial<Reservation>={}):Reservation=>({id:1,reference:'RES-1',customerId:1,customerFirstName:'Lina',customerLastName:'Test',checkInDate:day,checkOutDate:'2026-12-06',status:'CONFIRMED',adults:2,children:0,totalAmount:180,notes:'',rooms:[{roomId:1,roomNumber:'101',nightlyRate:180}],...overrides});

describe('dashboard dérivé des données métier',()=>{
 it('ignore les totaux obsolètes conservés dans une ancienne session',()=>{
  const data=records();data.summary.totalRooms=999;data.summary.occupiedRooms=999;data.rooms.push({...data.rooms[0],id:4,number:'104'});
  expect(deriveHotelData(data,day).summary).toMatchObject({totalRooms:4,occupiedRooms:0,availableRooms:4});
 });
 it('une réservation réduit la disponibilité sans annoncer une arrivée effectuée',()=>{
  const data=records();const reservations=[booking()];
  expect(summarize(data.rooms,reservations,day)).toMatchObject({availableRooms:2,occupiedRooms:0,todayArrivals:1});
  expect(roomState(data.rooms[0],reservations,day)).toBe('reserved');
  expect(occupancyForecast(data.rooms,reservations,day).map(p=>p.occupied)).toEqual([33,0,0,0,0,0,0]);
 });
 it('annulation, arrivée et départ mettent à jour les compteurs et le ménage',()=>{
  const data=records();const arrived=booking({status:'CHECKED_IN'});
  const checkedIn=applyServerMutation(data,'reservations',arrived,1,'check-in');
  expect(summarize(checkedIn.rooms,checkedIn.reservations,day)).toMatchObject({occupiedRooms:1,todayArrivals:0,availableRooms:2});
  const checkedOut=applyServerMutation(checkedIn,'reservations',{...arrived,status:'CHECKED_OUT'},1,'check-out');
  expect(summarize(checkedOut.rooms,checkedOut.reservations,day)).toMatchObject({occupiedRooms:0,availableRooms:3});
  expect(roomState(checkedOut.rooms[0],checkedOut.reservations,day)).toBe('dirty');
  expect(summarize(data.rooms,[booking({status:'CANCELLED'})],day).availableRooms).toBe(3);
 });
 it('compte une chambre une seule fois et exclut les chambres désactivées du graphique',()=>{
  const data=records();data.rooms[2].enabled=false;
  const reservations=[booking({status:'CHECKED_IN'}),booking({id:2,status:'CHECKED_IN'})];
  expect(summarize(data.rooms,reservations,day)).toMatchObject({totalRooms:2,occupiedRooms:1,availableRooms:1});
  expect(occupancyForecast(data.rooms,reservations,day)[0].occupied).toBe(50);
 });
 it('un séjour futur modifie la prévision à ses dates uniquement',()=>{
  const data=records();const reservations=[booking({checkInDate:'2026-12-06',checkOutDate:'2026-12-08'})];
  expect(summarize(data.rooms,reservations,day)).toMatchObject({availableRooms:3,todayArrivals:0});
  expect(occupancyForecast(data.rooms,reservations,day).map(p=>p.occupied)).toEqual([0,33,33,0,0,0,0]);
  expect(summarize(data.rooms,reservations,'2026-12-06')).toMatchObject({availableRooms:2,todayArrivals:1});
 });
 it('une modification de dates ou la désactivation d’une chambre change la prévision',()=>{
  const data=records();data.reservations=[booking()];
  const moved=applyServerMutation(data,'reservations',booking({checkInDate:'2026-12-06',checkOutDate:'2026-12-07'}),1);
  expect(occupancyForecast(moved.rooms,moved.reservations,day).map(p=>p.occupied)).toEqual([0,33,0,0,0,0,0]);
  const disabled=applyServerMutation(moved,'rooms',undefined,3,'disable');
  expect(occupancyForecast(disabled.rooms,disabled.reservations,day)[1].occupied).toBe(50);
 });
 it('conserve les prix historiques tout en actualisant le type et les noms affichés',()=>{
  const data=records();data.reservations=[booking()];
  const renamed=applyServerMutation(data,'room-types',{...data.types[0],name:'Confort',basePrice:250});
  const customer=applyServerMutation(renamed,'customers',{...data.customers[0],firstName:'Amira'});
  expect(customer.rooms[0]).toMatchObject({roomTypeName:'Confort',basePrice:250});
  expect(customer.reservations[0]).toMatchObject({customerFirstName:'Amira',totalAmount:180});
  expect(customer.reservations[0].rooms[0].nightlyRate).toBe(180);
 });
 it('garde un départ en attente jusqu’au check-out même si sa nuit est libérée',()=>{
  const data=records();const reservations=[booking({status:'CHECKED_IN',checkInDate:'2026-12-04',checkOutDate:day})];
  expect(summarize(data.rooms,reservations,day)).toMatchObject({occupiedRooms:1,todayDepartures:1,availableRooms:3});
  expect(occupancyForecast(data.rooms,reservations,day)[0].occupied).toBe(0);
 });
 it('affiche des valeurs nulles sans division par zéro pour un hôtel vide',()=>{
  expect(summarize([],[],day)).toMatchObject({totalRooms:0,occupiedRooms:0,availableRooms:0});
  expect(occupancyForecast([],[],day).every(point=>point.occupied===0)).toBe(true);
 });
});
