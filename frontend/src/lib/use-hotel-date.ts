import {useEffect,useState} from 'react';
import {today} from './domain';

export function useHotelDate(){
 const [date,setDate]=useState(today);
 useEffect(()=>{
  const update=()=>setDate(today());
  const interval=window.setInterval(update,30000);
  window.addEventListener('focus',update);
  document.addEventListener('visibilitychange',update);
  return()=>{window.clearInterval(interval);window.removeEventListener('focus',update);document.removeEventListener('visibilitychange',update)};
 },[]);
 return date;
}
