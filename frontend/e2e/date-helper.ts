import {expect,type Page} from '@playwright/test';
export async function pickDate(page:Page,label:string,date:string){
 await page.getByLabel(label,{exact:true}).click();
 const popup=page.locator('.date-picker-popover');
 // Tests use dates in the displayed month or the following one.
 const target=popup.locator(`[data-day="${date}"]:not([data-outside]) button`);
 if(!await target.count())await popup.getByRole('button',{name:'Aller au mois suivant'}).click();
 await target.click();await expect(popup).toHaveCount(0);
}
