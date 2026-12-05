import {describe,it,expect} from 'vitest';
import {available,overlaps,nights,roomBookings,dateAfter,displayDate,money} from './domain';
import {createDemo} from './demo';
describe('règles de disponibilité',()=>{
 it('préserve les millimes dans la devise TND',()=>{expect(money(180.125)).toContain('180,125');expect(money(180.125)).toContain('TND')});
 it('traite le départ comme exclusif',()=>expect(overlaps('2026-05-01','2026-05-03','2026-05-03','2026-05-06')).toBe(false));
 it('détecte un séjour inclus dans un autre',()=>expect(overlaps('2026-05-01','2026-05-10','2026-05-02','2026-05-03')).toBe(true));
 it('compte les nuits sur un changement de mois',()=>expect(nights('2026-02-27','2026-03-02')).toBe(3));
 it('ne bloque pas les chambres des réservations annulées',()=>{const d=createDemo();const r={...d.reservations[0],status:'CANCELLED' as const};expect(roomBookings(r.rooms[0].roomId,[r],r.checkInDate,r.checkOutDate)).toEqual([])});
 it('exclut les chambres désactivées et en maintenance',()=>{const d=createDemo();const disabled={...d.rooms[0],enabled:false};const maintenance={...d.rooms[1],housekeepingStatus:'MAINTENANCE' as const};expect(available([disabled,maintenance],[],'2026-05-01','2026-05-02')).toEqual([])});
 it('laisse le ménage indépendant de la disponibilité des dates',()=>{const d=createDemo();const room={...d.rooms[0],housekeepingStatus:'DIRTY' as const};expect(available([room],[],'2026-05-01','2026-05-02')).toHaveLength(1)});
 it('gère une date de formulaire vide sans erreur',()=>expect(displayDate('')).toBe('—'));
 it('avance une date sans conversion en UTC',()=>expect(dateAfter('2026-12-31',1)).toBe('2027-01-01'));
});