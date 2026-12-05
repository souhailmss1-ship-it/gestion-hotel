export type Role = 'ADMIN' | 'RECEPTIONIST';
export interface Session {token:string;userId:number;fullName:string;email:string;role:Role}
export interface RoomType {id:number;name:string;description:string;capacity:number;basePrice:number;enabled:boolean}
export interface Room {id:number;number:string;floor:number;roomTypeId:number;roomTypeName:string;basePrice:number;housekeepingStatus:'CLEAN'|'DIRTY'|'MAINTENANCE';enabled:boolean}
export interface Customer {id:number;firstName:string;lastName:string;email:string;phone:string}
export type ReservationStatus = 'PENDING'|'CONFIRMED'|'CHECKED_IN'|'CHECKED_OUT'|'CANCELLED';
export interface Reservation {id:number;reference:string;customerId:number;customerFirstName:string;customerLastName:string;checkInDate:string;checkOutDate:string;status:ReservationStatus;adults:number;children:number;totalAmount:number;notes:string;createdAt?:string;rooms:{roomId:number;roomNumber:string;nightlyRate:number}[]}
export interface Summary {totalRooms:number;occupiedRooms:number;availableRooms:number;todayReservations:number;todayArrivals:number;todayDepartures:number}
export interface HotelData {rooms:Room[];types:RoomType[];customers:Customer[];reservations:Reservation[];summary:Summary}
export type Resource = 'rooms'|'room-types'|'customers'|'reservations';
