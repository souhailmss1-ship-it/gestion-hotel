import {pickDate} from './date-helper';
import {test,expect,type Page} from '@playwright/test';
import type {HotelData} from '../src/types';
import {today,dateAfter} from '../src/lib/domain';

function fixture():HotelData{
 return {types:[{id:1,name:'Standard',description:'',capacity:2,basePrice:180,enabled:true}],customers:[{id:1,firstName:'Lina',lastName:'Accueil',email:'lina@example.com',phone:''}],rooms:[1,2,3].map(id=>({id,number:`10${id}`,floor:1,roomTypeId:1,roomTypeName:'Standard',basePrice:180,housekeepingStatus:'CLEAN',enabled:true})),reservations:[],summary:{totalRooms:999,occupiedRooms:999,availableRooms:999,todayReservations:999,todayArrivals:999,todayDepartures:999}};
}
async function seed(page:Page,data=fixture()){
 await page.addInitScript(data=>{if(!sessionStorage.getItem('maison.mode')){sessionStorage.setItem('maison.mode','demo');sessionStorage.setItem('maison.demo',JSON.stringify(data))}},data);
 await page.goto('/');await expect(page.getByRole('heading',{name:'Bonjour.'})).toBeVisible();
}
async function dashboard(page:Page){await page.locator('aside').getByRole('link',{name:'Tableau de bord',exact:true}).click();await expect(page.getByRole('heading',{name:/^Bonjour/})).toBeVisible()}
async function stat(page:Page,label:string,count:number){await expect(page.getByRole('button',{name:`${label} : ${count}`,exact:true})).toBeVisible()}
async function book(page:Page,start=today(),end=dateAfter(start,1)){
 await page.getByRole('button',{name:'Nouvelle réservation',exact:true}).first().click();
 await page.getByLabel('Client *',{exact:true}).selectOption('1');
 await pickDate(page,'Arrivée *',start);await pickDate(page,'Départ *',end);
 await page.getByRole('button',{name:'Rechercher les chambres'}).click();await page.getByRole('checkbox').first().check();
 await page.getByRole('button',{name:'Vérifier la réservation'}).click();await page.getByRole('button',{name:'Confirmer la réservation',exact:true}).click();
 await expect(page.getByRole('dialog')).toHaveCount(0);
}
test('compteurs, grille et prévision suivent les créations, annulations et opérations de réception',async({page})=>{
 await seed(page);await stat(page,'Chambres au total',3);await stat(page,'Chambres disponibles',3);
 await page.locator('aside').getByRole('link',{name:'Chambres',exact:true}).click();await page.getByRole('button',{name:'Ajouter une chambre'}).click();
 await page.getByLabel('Numéro de chambre *',{exact:true}).fill('104');await page.getByRole('button',{name:'Enregistrer',exact:true}).click();await dashboard(page);
 await stat(page,'Chambres au total',4);await stat(page,'Chambres disponibles',4);await expect(page.getByRole('button',{name:'Chambre 104 · Prête',exact:true})).toBeVisible();
 const curve=page.locator('.chart-container .recharts-area-curve');await expect(curve).toHaveAttribute('d',/.+/);const emptyCurve=await curve.getAttribute('d');
 await book(page);await stat(page,'Chambres disponibles',3);await stat(page,'Séjours confirmés',1);await stat(page,'Arrivées du jour',1);await stat(page,'Chambres occupées',0);
 await expect(page.getByRole('button',{name:'Chambre 101 · Réservée',exact:true})).toBeVisible();await expect(curve).not.toHaveAttribute('d',emptyCurve!);
 await page.reload();await stat(page,'Chambres disponibles',3);await stat(page,'Séjours confirmés',1);
 await page.getByRole('button',{name:'Accueillir',exact:true}).click();await page.getByRole('button',{name:'Annuler le séjour',exact:true}).click();await page.getByRole('button',{name:'Confirmer',exact:true}).click();await page.getByRole('button',{name:'Fermer',exact:true}).click();
 await stat(page,'Chambres disponibles',4);await stat(page,'Séjours confirmés',0);await stat(page,'Arrivées du jour',0);await expect(page.getByRole('button',{name:'Chambre 101 · Prête',exact:true})).toBeVisible();await expect(curve).toHaveAttribute('d',emptyCurve!);
 await book(page);await page.getByRole('button',{name:'Accueillir',exact:true}).click();await page.getByRole('button',{name:'Effectuer l’arrivée',exact:true}).click();await page.getByRole('button',{name:'Confirmer',exact:true}).click();await page.getByRole('button',{name:'Fermer',exact:true}).click();
 await stat(page,'Chambres occupées',1);await stat(page,'Arrivées du jour',0);await stat(page,'Séjours confirmés',0);await expect(page.getByRole('button',{name:'Chambre 101 · Occupée',exact:true})).toBeVisible();
 await page.locator('aside').getByRole('link',{name:'Réservations',exact:true}).click();await page.getByRole('button',{name:'Détails RES-DEMO2',exact:true}).click();await page.getByRole('button',{name:'Effectuer le départ',exact:true}).click();await page.getByRole('button',{name:'Confirmer',exact:true}).click();await page.getByRole('button',{name:'Fermer',exact:true}).click();await dashboard(page);
 await stat(page,'Chambres occupées',0);await stat(page,'Chambres disponibles',4);await expect(page.getByRole('button',{name:'Chambre 101 · À nettoyer',exact:true})).toBeVisible();await expect(curve).toHaveAttribute('d',emptyCurve!);
});
test('les indicateurs changent au passage au lendemain sans rechargement',async({page})=>{
 const day=today();const next=dateAfter(day,1);await page.clock.install({time:new Date(`${day}T12:00:00`)});await seed(page);
 await book(page,next,dateAfter(next,1));await stat(page,'Chambres disponibles',3);await stat(page,'Arrivées du jour',0);
 await page.clock.setSystemTime(new Date(`${next}T00:01:00`));await page.evaluate(()=>window.dispatchEvent(new Event('focus')));
 await stat(page,'Chambres disponibles',2);await stat(page,'Arrivées du jour',1);await expect(page.getByRole('button',{name:'Chambre 101 · Réservée',exact:true})).toBeVisible();
});
test('une création via le client HTTP actualise les données sans dépendre des anciens totaux serveur',async({page})=>{
 const data=fixture();let roomSaves=0;
 await page.route('**/api/v1/**',async route=>{
  const request=route.request();const endpoint=new URL(request.url()).pathname.replace('/api/v1','');
  if(endpoint==='/auth/login'){await route.fulfill({json:{token:'dashboard-test',userId:1,fullName:'Accueil Test',email:'test@example.com',role:'ADMIN'}});return}
  if(endpoint==='/rooms'&&request.method()==='POST'){const body=request.postDataJSON();const room={...data.rooms[0],...body,id:4,enabled:true,housekeepingStatus:'CLEAN' as const};data.rooms.push(room);roomSaves++;await route.fulfill({status:201,json:room});return}
  const responses:Record<string,unknown>={'/rooms':data.rooms,'/room-types':data.types,'/customers':data.customers,'/reservations':data.reservations,'/dashboard/summary':data.summary};await route.fulfill({json:responses[endpoint]||{}});
 });
 await page.goto('/');await page.getByLabel('Adresse email',{exact:true}).fill('test@example.com');await page.getByLabel('Mot de passe',{exact:true}).fill('test-password');await page.getByRole('button',{name:'Entrer dans mon espace'}).click();await stat(page,'Chambres au total',3);
 await page.locator('aside').getByRole('link',{name:'Chambres',exact:true}).click();await page.getByRole('button',{name:'Ajouter une chambre'}).click();await page.getByLabel('Numéro de chambre *',{exact:true}).fill('104');await page.getByRole('button',{name:'Enregistrer',exact:true}).click();await expect(page.getByRole('dialog')).toHaveCount(0);await dashboard(page);
 await stat(page,'Chambres au total',4);await stat(page,'Chambres disponibles',4);expect(roomSaves).toBe(1);
});
