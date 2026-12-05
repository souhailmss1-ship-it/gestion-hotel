import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';
export default defineConfig({
 plugins:[react(),tailwindcss()],
 server:{port:5173,proxy:{'/api':{
  target:process.env.API_PROXY_TARGET||'http://localhost:8080',changeOrigin:true,
  configure(proxy){proxy.on('error',(_error,_request,response)=>{
   if('writeHead' in response&&!response.headersSent){
    response.writeHead(503,{'Content-Type':'application/json; charset=utf-8'});
    response.end(JSON.stringify({status:503,message:'Le backend Java est inaccessible. Démarrez-le pour une connexion réelle ou choisissez « Explorer la démonstration » ci-dessous.'}));
   }
  })}
 }}},
 build:{rollupOptions:{output:{manualChunks:{charts:['recharts'],motion:['motion/react'],forms:['react-hook-form','zod']}}}}
});