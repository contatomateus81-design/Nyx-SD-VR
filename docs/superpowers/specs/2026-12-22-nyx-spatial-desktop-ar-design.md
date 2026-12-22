# NYX Spatial Desktop — Documento de Arquitetura

**Data:** 2026-12-22  
**Status:** Rascunho para aprovação do responsável pelo projeto  
**Produto:** NYX Spatial Desktop  
**Repositório:** https://github.com/contatomateus81-design/Nyx-SD-VR

## 1. Visão e objetivo

O NYX Spatial Desktop é um aplicativo Android nativo que transforma o espaço ao redor do usuário em uma área de trabalho aumentada. O telefone usa a câmera e os sensores para rastrear o ambiente e a posição do aparelho; o usuário cria, organiza e manipula janelas independentes por gestos.

A primeira versão terá **somente AR**. Não haverá modo VR/Cardboard nem dependência de um computador, spacedesk ou de outro dispositivo para fornecer a tela. O telefone executa o aplicativo e apresenta a experiência pela própria tela.

O projeto deve ser portátil entre aparelhos Android compatíveis, não otimizado exclusivamente para um único modelo.

## 2. Objetivos

- Apresentar janelas virtuais posicionadas no espaço ao redor do usuário.
- Manter as janelas estáveis no ambiente enquanto o telefone se movimenta, dentro dos limites do rastreamento disponível.
- Permitir várias janelas independentes, cada uma com seu próprio conteúdo Web.
- Oferecer disposição livre e layouts organizados de desktop/monitores, com alternância entre eles.
- Permitir criar, selecionar, mover, redimensionar, minimizar, restaurar e fechar janelas.
- Usar gestos de mão para operações comuns.
- Processar câmera e reconhecimento de gestos localmente no aparelho.
- Detectar e informar claramente os requisitos de compatibilidade antes de iniciar a sessão AR.
- Gerar APK por GitHub Actions, sem exigir compilação local no telefone.

## 3. Não objetivos da primeira versão

- VR, Cardboard ou headset como modo de visualização.
- Espelhamento de desktop de PC, spacedesk ou streaming de tela externa.
- Sincronização em nuvem, contas ou telemetria de vídeo.
- Reconhecimento de objetos/pessoas ou gravação contínua da câmera.
- Execução irrestrita de qualquer conteúdo Web como se fosse um navegador desktop completo.
- Garantir suporte a aparelhos sem rastreamento AR compatível.

## 4. Abordagens consideradas

### A. Android nativo com Kotlin — escolhida

Integra diretamente com câmera, sensores, ciclo de vida Android, WebView e permissões. Permite controlar consumo de memória e adaptar o app a diferentes dispositivos. Exige integração cuidadosa entre rastreamento, renderização 3D e conteúdo Web.

### B. Unity

Oferece ferramentas maduras para cenas 3D e AR, mas adiciona uma engine e uma camada de integração para WebViews e APIs Android. É mais pesada do que o necessário para um aplicativo cuja interface e conteúdo são majoritariamente janelas Web.

### C. Aplicação Web empacotada em Android

Acelera a criação de interfaces, mas limita o controle de câmera, rastreamento, sensores e composição espacial. Não é a melhor base para gestos e janelas ancoradas no ambiente.

**Decisão:** Kotlin nativo. Unity e Web empacotada ficam fora da base do produto.

## 5. Plataforma e tecnologias propostas

- **Linguagem e plataforma:** Kotlin, Android SDK e Gradle.
- **Rastreamento espacial:** Google ARCore, com verificação de disponibilidade e suporte em tempo de execução.
- **Renderização espacial:** Filament como candidato principal para a camada 3D. A integração concreta com o ciclo de frames do ARCore deverá ser validada em uma prova técnica antes de ser fixada.
- **Reconhecimento de mãos:** MediaPipe Hand Landmarker, executado localmente.
- **Conteúdo das janelas:** Android WebView, com instâncias e estado independentes por janela.
- **Sensores:** Android Sensor API para dados complementares de orientação e movimento.
- **Automação de build:** GitHub Actions para compilar, testar e publicar APKs de CI.
- **Linguagem nativa adicional:** C++/NDK somente se medições demonstrarem necessidade; não será requisito inicial.

As versões de SDK e bibliotecas serão fixadas no plano de implementação após verificar compatibilidade entre si e com o nível mínimo de Android escolhido.

## 6. Arquitetura lógica

### 6.1 App e ciclo de vida
Responsável por inicialização, permissões, verificação de compatibilidade, estados de sessão AR, pausa/retomada e tratamento de erros.

### 6.2 AR Session
Gerencia a sessão ARCore, tracking state, câmera, frames, planos/âncoras e eventos de perda ou recuperação de tracking. A aplicação não deve iniciar uma sessão como se o tracking estivesse válido quando o ARCore informar estado limitado ou indisponível.

### 6.3 Camera e percepção
O ARCore será o proprietário do fluxo de câmera durante a sessão espacial. Os frames necessários ao MediaPipe serão obtidos pelo caminho suportado pelo ARCore, com conversão de formato e rotação controladas. Não se deve abrir simultaneamente uma sessão CameraX independente para disputar a mesma câmera. CameraX poderá ser usado em telas ou fluxos separados, se houver necessidade comprovada.

### 6.4 Gesture Engine
Converte landmarks das mãos em gestos estáveis e eventos de interação. Deve usar limiares configuráveis, suavização, debounce e estados de início/manutenção/fim do gesto. A inferência deve ocorrer em thread apropriada e não bloquear a renderização.

### 6.5 Spatial Engine
Mantém coordenadas, transformações, âncoras, distância, orientação e relação entre janelas e ambiente. O estado de tracking deve ser refletido na interface; quando o tracking for perdido, a aplicação deve evitar reposicionar silenciosamente as janelas.

### 6.6 Window Manager
Mantém o ciclo de vida e o estado de cada janela: identificador, posição, orientação, tamanho, foco, conteúdo, visibilidade e estado de suspensão. Também gerencia limites de janelas e layouts.

### 6.7 Web Content
Cada janela possui contexto WebView independente. Navegação, foco, toque/clique, rolagem, teclado e histórico devem ser associados à janela correta. Conteúdo oculto ou minimizado poderá ser suspenso para economizar recursos.

### 6.8 Layout Manager
Suporta dois arranjos selecionáveis:
- **Livre/misto:** janelas posicionadas individualmente no espaço.
- **Organizado:** janelas encaixadas em uma composição semelhante a monitores/desktop.

A troca de layout reorganiza a disposição sem apagar o conteúdo ou fechar janelas.

### 6.9 Settings e diagnóstico
Expõe sensibilidade de gestos, preferências de layout, limite de janelas e diagnóstico de compatibilidade/desempenho. Não deve expor dados privados de câmera.

## 7. Interação e gestos iniciais

Os gestos abaixo são a proposta inicial acordada para orientar o protótipo; parâmetros e ergonomia serão ajustados por testes.

| Gesto | Ação pretendida | Regra |
|---|---|---|
| Pinça entre polegar e indicador | Agarrar e mover uma janela | Ao soltar, a janela mantém a nova posição |
| Indicador apontado/toque | Selecionar ou clicar | O alvo deve ser destacado antes de confirmar quando houver ambiguidade |
| Mão aberta | Criar nova janela WebView | Disparar uma vez por abertura do gesto, não repetidamente enquanto a mão permanecer aberta |

O motor de gestos deve prever estados neutros, transições, tolerância a pequenas oscilações e cancelamento quando a mão sair do campo de visão. A interface deve oferecer alternativa por toque na tela para operações essenciais e acessibilidade.

## 8. Janelas e conteúdo

- Cada janela terá identidade e estado independentes.
- A criação de uma janela não fechará as janelas existentes.
- O usuário poderá mover, redimensionar, focar, minimizar/restaurar e fechar janelas.
- A navegação Web deverá aplicar práticas de segurança do Android WebView; conteúdo não confiável não receberá interfaces JavaScript privilegiadas.
- Downloads, novas janelas, permissões Web, pop-ups e navegação externa terão políticas explícitas.
- Um limite inicial configurável será definido durante a implementação, com valor conservador baseado em testes de memória e desempenho.
- A aplicação salvará preferências e metadados de disposição localmente. Sessões Web e dados de sites não serão exportados ou sincronizados sem decisão explícita futura.

### Risco técnico: WebView em superfície 3D

Uma WebView Android não se torna automaticamente uma textura 3D interativa. A composição visual, atualização de conteúdo e mapeamento de coordenadas de toque entre uma superfície espacial e a WebView precisam de uma prova técnica. A implementação deverá escolher a estratégia que preserve legibilidade, atualização fluida e interação confiável; não se deve assumir que uma captura de tela periódica seja suficiente para conteúdo dinâmico.

## 9. Privacidade e segurança

- Frames de câmera e landmarks de mãos serão processados no dispositivo.
- O aplicativo não enviará vídeo, imagens da câmera ou landmarks para servidores.
- Não haverá gravação contínua de câmera.
- Permissões serão solicitadas no momento em que a função correspondente for usada, com explicação clara.
- Dados locais de configuração e layout serão mínimos.
- WebViews terão navegação e permissões controladas; pontes JavaScript nativas serão evitadas ou limitadas a conteúdo próprio e confiável.
- Logs de diagnóstico não devem conter imagens, conteúdo de páginas, tokens ou dados pessoais.
- O usuário poderá encerrar a sessão AR e revogar a permissão de câmera nas configurações do Android.

## 10. Compatibilidade e desempenho

- A compatibilidade ARCore será verificada dinamicamente usando as APIs oficiais, sem confiar apenas no nome comercial do aparelho.
- O app deverá distinguir: ARCore não suportado, serviços ausentes/desatualizados, permissão negada, tracking limitado e sessão pronta.
- A experiência espacial completa exige aparelho compatível e tracking funcional. Não será prometido suporte completo em dispositivos não certificados.
- A câmera traseira será a configuração inicial preferida.
- Resolução de inferência, frequência de reconhecimento, qualidade de renderização e quantidade de WebViews deverão ser adaptáveis ao hardware.
- Renderização e inferência não poderão bloquear a thread principal.
- O app deverá monitorar memória, temperatura indiretamente quando APIs permitirem, estabilidade de frames e recuperação após perda de tracking.
- A perda temporária de tracking deve preservar o estado lógico das janelas e restaurar a experiência quando o tracking voltar, sem saltos arbitrários.
- O suporte a arquiteturas de CPU será definido por matriz de testes; ARM64 será o alvo inicial de distribuição.

## 11. Build e distribuição

GitHub Actions será o fluxo padrão de compilação. O repositório manterá código-fonte, documentação e workflows. Builds de pull request poderão executar verificações e testes; builds de branch/tag poderão gerar APK de teste ou release conforme configuração futura.

Chaves de assinatura de release não serão armazenadas no repositório. Segredos de assinatura, caso usados, ficarão em GitHub Actions Secrets. APKs de CI não assinados para distribuição pública serão identificados como builds de teste.

## 12. Critérios de aceitação do produto

1. O aplicativo inicia e apresenta diagnóstico de compatibilidade antes de iniciar a experiência AR.
2. Em aparelho compatível, inicia sessão AR e apresenta conteúdo virtual no ambiente.
3. Uma janela ancorada permanece espacialmente estável dentro da tolerância observada enquanto o telefone se movimenta e o tracking está normal.
4. Criar uma janela não fecha nem substitui as anteriores.
5. Cada janela mantém navegação e estado independentes.
6. Pinça move uma janela e a posição é mantida ao soltar.
7. O gesto de mão aberta cria somente uma janela por ativação.
8. O gesto de apontar permite selecionar e interagir com o alvo correto.
9. Os layouts livre e organizado podem ser alternados sem perder conteúdo.
10. Perda de tracking, negação de permissão e indisponibilidade do ARCore são comunicadas sem travar o aplicativo.
11. O processamento de câmera e gestos ocorre localmente.
12. GitHub Actions gera um APK de teste reproduzível.

Os limites quantitativos de FPS, latência, memória, temperatura e número de janelas serão estabelecidos após a prova técnica e testes em aparelhos reais; não serão inventados antes das medições.

## 13. Riscos e provas técnicas obrigatórias

Antes de consolidar escolhas de implementação, o plano deverá incluir provas pequenas para:

1. Iniciar ARCore e renderizar o fundo da câmera e um objeto ancorado com a tecnologia 3D selecionada.
2. Obter frames da sessão ARCore e alimentar MediaPipe sem abrir uma segunda sessão concorrente de câmera.
3. Renderizar uma WebView como conteúdo de janela espacial e mapear interação com precisão aceitável.
4. Medir o custo de duas ou mais WebViews, hand tracking e renderização simultâneos.
5. Verificar a matriz de aparelhos ARCore e os estados de compatibilidade.

Se Filament não atender à integração necessária com ARCore ou às superfícies WebView, a camada de renderização poderá ser revista antes de investir no restante do produto. Essa mudança não altera o compromisso com Kotlin nativo e AR espacial completo.

## 14. Estrutura de módulos proposta

A separação física em módulos Gradle será decidida no plano, evitando modularização prematura. A separação lógica inicial será:

- `app`: inicialização, navegação e ciclo de vida.
- `ar`: sessão ARCore e tracking.
- `perception`: frames e MediaPipe.
- `gestures`: interpretação de gestos.
- `spatial`: coordenadas, âncoras e renderização.
- `windows`: ciclo de vida e estado das janelas.
- `webcontent`: WebViews e políticas de navegação.
- `layouts`: layouts livre e organizado.
- `settings`: preferências, diagnóstico e persistência local.

## 15. Decisões confirmadas e decisões em aberto

### Confirmadas pelo responsável pelo projeto
- Nome de trabalho: NYX Spatial Desktop.
- Android nativo com Kotlin.
- Primeira versão exclusivamente AR.
- Experiência espacial completa como prioridade, mesmo que exija outro telefone compatível.
- Aplicativo independente, sem PC, spacedesk ou tela externa.
- Layout misto: janelas livres e organização semelhante a monitores.
- Gestos iniciais: pinça para mover, indicador para selecionar/interagir, mão aberta para criar janela.
- GitHub e GitHub Actions como fluxo de desenvolvimento/build.

### Propostas técnicas deste documento, sujeitas à revisão
- ARCore para tracking e câmera da sessão.
- MediaPipe Hand Landmarker para reconhecimento local.
- Filament como candidato de renderização 3D, condicionado à prova técnica.
- Android WebView para conteúdo independente de cada janela.
- Persistência local de preferências e metadados de layout.
- ARM64 como alvo inicial de APK.

### A decidir no plano de implementação
- Versões exatas de Android SDK, Gradle e bibliotecas.
- Estratégia final de composição e input das WebViews no espaço 3D.
- Organização física dos módulos Gradle.
- Limite inicial de janelas e metas mensuráveis de desempenho.
- Estratégia de testes em aparelhos físicos compatíveis.
- Política de assinatura e distribuição de APKs.

---

**Próximo gate:** revisão e aprovação deste documento pelo responsável pelo projeto. Nenhum código, scaffold ou dependência será criado antes dessa aprovação. Após aprovação, será escrito um plano de implementação detalhado separado.
