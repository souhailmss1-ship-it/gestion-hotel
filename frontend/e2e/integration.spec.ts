import {test,expect} from '@playwright/test';
import {createDemo} from '../src/lib/demo';
import {available,today,dateAfter} from '../src/lib/domain';
test('client HTTP réel : connexion Bearer et récupération après conflit 409',async({page})=>{
 const d=createDemo();let authorization='';let loginBody:unknown;let bookingBody:Record<string,unknown>|undefined;
 await page.route('**/api/v1/**',async route=>{const req=route.request();const path=new URL(req.url()).pathname.replace('/api/v1','');const headers=req.headers();if(path!=='/auth/login')authorization=headers.authorization||'';
 if(path==='/auth/login'){loginBody=req.postDataJSON();await route.fulfill({json:{token:'test-session-token',userId:1,fullName:'Accueil Test',email:'accueil@example.com',role:'ADMIN'}});return}
 if(path==='/reservations'&&req.method()==='POST'){bookingBody=req.postDataJSON();await route.fulfill({status:409,json:{message:'Une chambre a été réservée entre-temps.'}});return}
 const response:Record<string,unknown>={'/rooms':d.rooms,'/room-types':d.types,'/customers':d.customers,'/reservations':d.reservations,'/dashboard/summary':d.summary,'/rooms/availability':available(d.rooms,d.reservations,today(),dateAfter(today(),1))};
 await route.fulfill({json:response[path]||{}});
 });
 await page.goto('/');await page.getByLabel('Adresse email',{exact:true}).fill('accueil@example.com');await page.getByLabel('Mot de passe',{exact:true}).fill('test-password');await page.getByRole('button',{name:'Entrer dans mon espace'}).click();await expect(page.getByRole('heading',{name:'Bonjour, Accueil.'})).toBeVisible();expect(loginBody).toEqual({email:'accueil@example.com',password:'test-password'});expect(authorization).toBe('Bearer test-session-token');await expect(page.locator('.demo-banner')).toHaveCount(0);
 await page.getByRole('button',{name:'Nouvelle réservation',exact:true}).first().click();await page.getByLabel('Client *',{exact:true}).selectOption('1');await page.getByRole('button',{name:'Rechercher les chambres'}).click();await page.getByRole('checkbox').first().check();await page.getByRole('button',{name:'Vérifier la réservation'}).click();await page.getByRole('button',{name:'Confirmer la réservation'}).click();await expect(page.getByRole('alert')).toContainText('n’est plus disponible');await expect(page.getByRole('button',{name:'Rechercher les chambres'})).toBeVisible();expect(bookingBody?.customerId).toBe(1);expect(bookingBody?.roomIds).toBeInstanceOf(Array);await page.getByRole('button',{name:'Rechercher les chambres'}).click();await expect(page.getByRole('checkbox').first()).toBeVisible();
});
test('administration : création de type, chambre, état ménage et désactivation',async({page})=>{
 await page.goto('/');await page.getByRole('button',{name:'Explorer la démonstration'}).click();await page.locator('aside').getByRole('link',{name:'Types de chambres',exact:true}).click();await page.getByRole('button',{name:'Ajouter un type'}).click();await page.getByLabel('Nom du type *',{exact:true}).fill('Suite Terrasse');await page.getByLabel('Capacité *',{exact:true}).fill('4');await page.getByLabel('Tarif par nuit (TND) *',{exact:true}).fill('560');await page.getByRole('button',{name:'Enregistrer',exact:true}).click();await expect(page.getByRole('heading',{name:'Suite Terrasse',exact:true})).toBeVisible();
 await page.locator('aside').getByRole('link',{name:'Chambres',exact:true}).click();await page.getByRole('button',{name:'Ajouter une chambre'}).click();await page.getByLabel('Numéro de chambre *',{exact:true}).fill('999');await page.getByLabel('Type de chambre *',{exact:true}).selectOption({label:'Suite Terrasse'});await page.getByRole('button',{name:'Enregistrer',exact:true}).click();await page.getByRole('textbox',{name:'Rechercher une chambre…'}).fill('999');await page.getByRole('button',{name:'Gérer la chambre'}).click();await page.getByLabel('État de la chambre',{exact:true}).selectOption('DIRTY');await page.getByRole('button',{name:'Enregistrer',exact:true}).click();await expect(page.locator('.room-card').getByText('À nettoyer',{exact:true})).toBeVisible();await page.getByRole('button',{name:'Désactiver la chambre 999'}).click();await page.getByRole('button',{name:'Désactiver',exact:true}).click();await expect(page.locator('.room-card').getByText('Désactivée',{exact:true})).toBeVisible();
});
test('démonstration réceptionniste : accès sans backend et rôle conservé après actualisation',async({page})=>{
 const apiRequests:string[]=[];
 page.on('request',request=>{if(request.url().includes('/api/v1/'))apiRequests.push(request.url())});
 await page.goto('/');
 const admin=page.getByRole('radio',{name:'Administrateur',exact:true});
 const receptionist=page.getByRole('radio',{name:'Réceptionniste',exact:true});
 await expect(admin).toBeChecked();
 await admin.focus();await admin.press('ArrowRight');await expect(receptionist).toBeChecked();
 await receptionist.press('ArrowLeft');await expect(admin).toBeChecked();
 await page.getByRole('group',{name:'Profil de démonstration'}).screenshot({path:'artifacts/role-selector-desktop.png'});
 await page.setViewportSize({width:390,height:844});
 await page.getByRole('group',{name:'Profil de démonstration'}).screenshot({path:'artifacts/role-selector-mobile.png'});
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth)).toBe(true);
 await page.setViewportSize({width:1440,height:1000});
 await receptionist.check();
 await page.getByRole('button',{name:'Explorer la démonstration'}).click();
 await expect(page.getByRole('heading',{name:'Bonjour.'})).toBeVisible();
 await expect(page.locator('aside').getByRole('link',{name:'Utilisateurs',exact:true})).toHaveCount(0);
 await expect(page.locator('.account-trigger')).toContainText('Réceptionniste');
 await page.locator('aside').getByRole('link',{name:'Chambres',exact:true}).click();
 await expect(page.getByRole('heading',{name:'Vos chambres.'})).toBeVisible();
 await expect(page.getByRole('button',{name:'Ajouter une chambre'})).toHaveCount(0);
 await page.reload();
 await expect(page.getByRole('heading',{name:'Vos chambres.'})).toBeVisible();
 await expect(page.getByRole('button',{name:'Ajouter une chambre'})).toHaveCount(0);
 await page.locator('aside').getByRole('link',{name:'Réservations',exact:true}).click();
 await page.getByRole('button',{name:'Nouvelle réservation',exact:true}).first().click();
 await expect(page.getByRole('dialog')).toBeVisible();
 await page.getByRole('button',{name:'Fermer',exact:true}).click();
 await page.locator('aside').getByRole('link',{name:'Paramètres',exact:true}).click();
 await expect(page.locator('.detail-list dd').getByText('Réceptionniste',{exact:true})).toBeVisible();
 expect(apiRequests).toEqual([]);
});

test('backend indisponible : explication et accès à la démonstration',async({page})=>{
 await page.route('**/api/v1/auth/login',route=>route.fulfill({status:503,json:{message:'Le backend Java est inaccessible. Choisissez « Explorer la démonstration ».'}}));
 await page.goto('/');
 await page.getByLabel('Adresse email',{exact:true}).fill('admin@hotel.tn');
 await page.getByLabel('Mot de passe',{exact:true}).fill('Admin@123');
 await page.getByRole('button',{name:'Entrer dans mon espace'}).click();
 await expect(page.getByRole('alert')).toContainText('backend Java est inaccessible');
 await page.getByRole('button',{name:'Explorer la démonstration'}).click();
 await expect(page.getByRole('heading',{name:'Bonjour.'})).toBeVisible();
 await expect(page.locator('aside').getByRole('link',{name:'Utilisateurs',exact:true})).toBeVisible();
});