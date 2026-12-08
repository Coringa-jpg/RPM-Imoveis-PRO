# RPM IMÓVEIS PRO — v1.0 (base funcional)
Desenvolvido por Rafael Patrício Miranda. Interface responsiva em português.

## Testar no Chrome
Abra `www/index.html` no Chrome. Para usar a versão web instalável, publique a pasta `www` em hospedagem HTTPS. No computador também pode executar `python -m http.server 8080 --directory www` e abrir http://localhost:8080. O mapa depende de acesso à internet (Leaflet e OpenStreetMap). Cadastro, CRM e backup local funcionam sem o mapa. O modo local não exige conta, não criptografa os registros e não deve ser usado em dispositivos compartilhados.

## Publicar site e gerar APK
Em Settings → Pages, selecione GitHub Actions como fonte. Na aba Actions, execute `RPM Imóveis PRO - APK e site` (Run workflow, usando a branch padrão). O fluxo compila o APK debug, gera os ícones, publica o APK de teste em Releases e publica a pasta www em GitHub Pages. Os jobs são independentes.
- APK: https://github.com/Coringa-jpg/RPM-Imoveis-PRO/releases
- Site: consulte Settings → Pages para confirmar o endereço após a publicação.
- Build de teste debug: faça backup antes de atualizar; builds de runners diferentes podem ter assinaturas diferentes. Para produção use assinatura própria estável.

## Sincronização manual segura por conta
1. Crie um projeto Supabase dedicado. Em SQL Editor, execute `supabase.sql`. Mantenha a verificação de e-mail habilitada em Authentication e configure os URLs de confirmação para o endereço real do seu site.
2. No sistema, Configurações e backup → preencha a URL do projeto e a chave **pública** anon/publishable. Nunca use `service_role` ou chaves secretas. Repita no APK e no site.
3. Crie uma conta, confirme o e-mail, e faça login nos dois dispositivos. Use Enviar dados à nuvem no dispositivo com a base atual, e Baixar dados da nuvem no outro. A operação substitui a base inteira após confirmação; NÃO há sincronização automática nem mesclagem concorrente. Faça backups antes de trocar de dispositivo. Sessões são mantidas em memória até sair/recarregar. Não há recuperação de senha neste cliente inicial.

## Funcionalidades
- Cadastro de imóveis, pinos V, A e V/A, ajuste manual de coordenadas, filtros e agrupamento por coordenadas.
- Fotos reduzidas armazenadas no navegador (até oito por imóvel), backup JSON completo e exportação CSV.
- Clientes, compatibilidade por critérios, anunciantes agrupados, negociação, agenda mensal, estimativa de comissões e rentabilidade.
- Busca assistida por links do Google filtrados por plataforma, geração de texto, catálogo HTML exportável e prévia privada.
- Comparação por metro quadrado baseada em registros locais, histórico de preços e possíveis duplicidades.
- Temas claro/escuro/automático, instruções nos formulários e central de ajuda.

## Limitações e próximos passos
O APK não foi compilado neste ambiente (sem Android SDK); o workflow precisa ser executado e validado no repositório. A hospedagem, o Supabase e as credenciais não foram criados. O mapa e o geocodificador externos precisam de internet, seguem limites de uso e não foram verificados ao vivo. O mapa não possui contornos de bairros ou catálogo completo de ruas. Não há integração oficial de portais, coleta automática, publicação simultânea, IA generativa, OCR, estúdio de fotos, documentos legais, autenticação de acesso ao armazenamento local, recuperação de senha ou sincronização automática. O armazenamento local tem cota pequena; para produção, migrar fotos para storage privado, usar banco estruturado, autenticação obrigatória e sincronização de registros com conflitos. O catálogo público é um arquivo exportado, não um portal hospedado e sincronizado. Revise LGPD, permissões de divulgação, atribuição cartográfica e condições de uso dos serviços antes de utilizar dados reais de clientes ou publicar comercialmente.