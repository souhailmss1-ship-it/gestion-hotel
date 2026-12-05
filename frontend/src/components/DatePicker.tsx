import {useRef,useState,type AriaAttributes} from 'react';
import * as Popover from '@radix-ui/react-popover';
import {DayPicker} from 'react-day-picker';
import 'react-day-picker/style.css';
import {fr} from 'react-day-picker/locale';
import {format,parseISO,isValid} from 'date-fns';
import {CalendarDays,ChevronDown} from 'lucide-react';

type Props=AriaAttributes&{
 id?:string; value:string; onChange:(value:string)=>void; onBlur?:()=>void;
 min?:string; max?:string; clearable?:boolean; disabled?:boolean;
};
const asDate=(value?:string)=>{const date=value?parseISO(value):undefined;return date&&isValid(date)?date:undefined};

/** ISO dates at the API boundary, French dates throughout the interface. */
export function DatePicker({id,value,onChange,onBlur,min,max,clearable=false,disabled,...aria}:Props){
 const [open,setOpen]=useState(false);
 const content=useRef<HTMLDivElement>(null);
 const selected=asDate(value),minimum=asDate(min),maximum=asDate(max);
 const choose=(date:Date|undefined)=>{if(date){onChange(format(date,'yyyy-MM-dd'));setOpen(false)}};
 const now=new Date();
 const todayDisabled=!!((minimum&&format(now,'yyyy-MM-dd')<min!)||(maximum&&format(now,'yyyy-MM-dd')>max!));
 return <Popover.Root open={open} onOpenChange={setOpen} modal>
  <Popover.Trigger asChild><button type="button" id={id} className={`date-picker-trigger ${!selected?'date-picker-empty':''}`} disabled={disabled} onBlur={onBlur} {...aria}>
   <CalendarDays size={17} aria-hidden="true"/><span>{selected?format(selected,'dd MMM yyyy',{locale:fr}):'Choisir une date'}</span><ChevronDown size={15} aria-hidden="true"/>
  </button></Popover.Trigger>
  <Popover.Portal><Popover.Content ref={content} className="date-picker-popover" sideOffset={8} collisionPadding={12} align="start" aria-label="Choisir une date" onOpenAutoFocus={e=>{e.preventDefault();content.current?.querySelector<HTMLButtonElement>('.rdp-day_button[tabindex="0"]')?.focus()}}>
   <div className="date-picker-heading"><CalendarDays size={16}/><span>Votre calendrier</span><span>FR</span></div>
   {open&&<DayPicker mode="single" locale={fr} weekStartsOn={1} selected={selected} defaultMonth={selected||minimum||now} onSelect={choose} autoFocus required showOutsideDays fixedWeeks disabled={[...(minimum?[{before:minimum}]:[]),...(maximum?[{after:maximum}]:[])]}/>}
   <div className="date-picker-footer"><button type="button" disabled={todayDisabled} onClick={()=>choose(now)}>Aujourd’hui</button>{clearable&&<button type="button" disabled={!value} onClick={()=>{onChange('');setOpen(false)}}>Effacer</button>}<Popover.Close type="button">Fermer</Popover.Close></div>
  </Popover.Content></Popover.Portal>
 </Popover.Root>;
}
