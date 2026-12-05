import {useId} from 'react';
import {Check,KeyRound,ShieldCheck} from 'lucide-react';
import type {Role} from '../types';

export function DemoRolePicker({value,onChange}:{value:Role;onChange:(role:Role)=>void}){
 const name=useId();
 return <fieldset className="demo-role-picker">
  <legend>Profil de démonstration</legend>
  <div className="demo-role-options">
   {([{role:'ADMIN',label:'Administrateur',icon:ShieldCheck},{role:'RECEPTIONIST',label:'Réceptionniste',icon:KeyRound}] as const).map(({role,label,icon:Icon})=><label className="demo-role-choice" key={role}>
    <input className="demo-role-input" type="radio" name={name} value={role} checked={value===role} onChange={()=>onChange(role)}/>
    <span className="demo-role-content"><Icon size={17} strokeWidth={1.7} aria-hidden="true"/><span>{label}</span><Check className="demo-role-check" size={13} strokeWidth={2} aria-hidden="true"/></span>
   </label>)}
  </div>
  <p className="demo-role-description" aria-live="polite">{value==='ADMIN'?'Supervisez l’hôtel et gérez les chambres.':'Accueillez les clients et gérez les séjours.'}</p>
 </fieldset>;
}
