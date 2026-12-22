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
- **Captura de câmera:** CameraX, com um único proprietário do dispositivo de câmera durante a experiência espacial.
- **Sensores inerciais:** Android Sensor API (giroscópio e acelerômetro), com timestamps monotônicos e sincronização com os frames da câmera.
- **Rastreamento espacial:** sistema Visual-Inertial SLAM próprio do produto, integrado por uma interface nativa. Nenhuma dependência obrigatória do Google ARCore.
- **Motor SLAM:** ainda não selecionado. A prova técnica deve avaliar integração Android/NDK, licença, suporte a câmera monocular + IMU, persistência de mapas, relocalização em sessões futuras, consumo de CPU/RAM e desempenho em aparelhos reais. ORB-SLAM3 é apenas um candidato de pesquisa, não uma dependência aprovada.
- **Reconhecimento de mãos:** MediaPipe Hand Landmarker, executado localmente. O pipeline deve receber frames sem disputar a câmera com CameraX ou com o SLAM.
- **Renderização espacial:** Filament como candidato principal, sujeito a uma prova independente; OpenGL ES permanece como alternativa.
- **Conteúdo das janelas:** Android WebView, com instâncias e estado independentes por janela.
- **Persistência:** mapas espaciais, descritores/referências de relocalização e poses de janelas armazenados localmente, com versionamento e migração.
- **Automação de build:** GitHub Actions para compilar, testar e publicar APKs de CI.
- **Linguagem nativa adicional:** C++/NDK poderá ser necessária para o motor SLAM; só será introduzida após a prova técnica confirmar a necessidade e a viabilidade.

As versões de SDK e bibliotecas serão fixadas no plano após verificar compatibilidade, licenças e requisitos do motor de SLAM selecionado.

## 6. Arquitetura lógica

### 6.1 App e ciclo de vida
Responsável por inicialização, permissões, verificação de compatibilidade, estados de sessão AR, pausa/retomada e tratamento de erros.

### 6.2 Camera and Sensor Lifecycle
Gerencia a permissão e o ciclo de vida da câmera CameraX e dos sensores Android. Deve garantir um único fluxo de câmera, timestamps consistentes, encerramento seguro em pausa/retomada e entrega limitada de frames aos consumidores. O giroscópio e o acelerômetro complementam o rastreamento visual; não substituem observações visuais para relocalização de longo prazo.

### 6.3 Visual-Inertial SLAM
Estima pose e movimento do aparelho a partir de imagens e medições inerciais, mantém um mapa local de características do ambiente e suporta relocalização contra mapas persistidos. Deve expor estados explícitos (inicializando, rastreando, tracking degradado, perdido, relocalizando e erro), qualidade/confiança e identificador do mapa ativo. O motor será isolado atrás de uma interface para permitir substituição sem alterar Window Manager ou UI.

### 6.4 Gesture Engine
Converte landmarks das mãos em gestos estáveis e eventos de interação. Deve usar limiares configuráveis, suavização, debounce e estados de início/manutenção/fim do gesto. A inferência deve ocorrer em thread apropriada e não bloquear a renderização.

### 6.6 Spatial Engine
Mantém coordenadas, transformações, poses de câmera, mapas e relação entre janelas e ambiente. As janelas são vinculadas a um mapa persistido e a poses nesse referencial. O estado de tracking/relocalização deve ser refletido na interface; se o mapa não for reconhecido com confiança suficiente, a aplicação não deve fingir que reencontrou as posições nem reposicionar silenciosamente as janelas.

### 6.7 Window Manager
Mantém o ciclo de vida e o estado de cada janela: identificador, posição, orientação, tamanho, foco, conteúdo, visibilidade e estado de suspensão. Também gerencia limites de janelas e layouts.

### 6.8 Web Content
Cada janela possui contexto WebView independente. Navegação, foco, toque/clique, rolagem, teclado e histórico devem ser associados à janela correta. Conteúdo oculto ou minimizado poderá ser suspenso para economizar recursos.

### 6.9 Layout Manager
Suporta dois arranjos selecionáveis:
- **Livre/misto:** janelas posicionadas individualmente no espaço.
- **Organizado:** janelas encaixadas em uma composição semelhante a monitores/desktop.

A troca de layout reorganiza a disposição sem apagar o conteúdo ou fechar janelas.

### 6.10 Settings e diagnóstico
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

- A experiência espacial não dependerá da certificação ARCore. A compatibilidade será determinada por capacidades reais: câmera traseira acessível, giroscópio, acelerômetro, calibração intrínseca suficiente, suporte ABI e desempenho medido do motor SLAM.
- A câmera traseira será a configuração inicial preferida.
- O app deve verificar sensores e câmera disponíveis antes de iniciar o mapeamento, sem presumir capacidades pelo nome comercial do aparelho.
- A qualidade do rastreamento depende de iluminação, textura visual, movimento, calibração e características do ambiente. Ambientes visualmente pobres, superfícies repetitivas e mudanças grandes no cenário podem impedir a relocalização.
- Monocular SLAM pode apresentar ambiguidade de escala durante a inicialização; a prova técnica deve documentar como o sistema escolhido estima escala e como isso afeta medidas/posicionamento.
- Resolução de inferência, frequência de reconhecimento, qualidade de renderização e quantidade de WebViews deverão ser adaptáveis ao hardware.
- Renderização, SLAM e inferência não poderão bloquear a thread principal. Frames devem usar filas limitadas com política latest-frame para evitar latência crescente.
- O app deverá monitorar memória, temperatura indiretamente quando APIs permitirem, estabilidade de frames, latência e recuperação após perda de tracking.
- Mapas e posições de janelas serão persistidos localmente. A recuperação só será confirmada quando a relocalização atingir critérios de confiança testados; caso contrário, a UI solicitará novo mapeamento ou oferecerá modo não ancorado claramente identificado.
- O processamento de câmera, landmarks e mapas será local por padrão. Não haverá upload de imagens ou mapas para serviços externos.
- ARM64 será o alvo inicial de distribuição, sujeito à compatibilidade do NDK e do motor SLAM escolhido.

## 11. Build e distribuição

GitHub Actions será o fluxo padrão de compilação. O repositório manterá código-fonte, documentação e workflows. Builds de pull request poderão executar verificações e testes; builds de branch/tag poderão gerar APK de teste ou release conforme configuração futura.

Chaves de assinatura de release não serão armazenadas no repositório. Segredos de assinatura, caso usados, ficarão em GitHub Actions Secrets. APKs de CI não assinados para distribuição pública serão identificados como builds de teste.

## 12. Critérios de aceitação do produto

1. O aplicativo inicia e verifica câmera e sensores sem exigir ARCore.
2. O usuário pode iniciar e encerrar a captura de câmera de forma explícita, com ciclo de vida seguro.
3. O sistema estima movimento e pose usando câmera e sensores inerciais.
4. Um ambiente mapeado pode ser salvo localmente e reconhecido novamente em uma sessão posterior, dentro das limitações documentadas.
5. Uma janela vinculada a um mapa recuperado retorna à sua pose salva sem saltos arbitrários quando a relocalização é confiável.
6. Se o ambiente não puder ser reconhecido, o app informa a condição e não afirma que a janela está ancorada corretamente.
7. Criar uma janela não fecha nem substitui as anteriores.
8. Cada janela mantém navegação e estado independentes.
9. Pinça move uma janela e a posição é mantida ao soltar.
10. O gesto de mão aberta cria somente uma janela por ativação.
11. O gesto de apontar permite selecionar e interagir com o alvo correto.
12. Os layouts livre e organizado podem ser alternados sem perder conteúdo.
13. Perda de tracking, negação de permissão e indisponibilidade de sensores são comunicadas sem travar o aplicativo.
14. O processamento de câmera, SLAM e gestos ocorre localmente.
15. GitHub Actions gera um APK de teste reproduzível.

Os limites quantitativos de FPS, latência, memória, temperatura, precisão de relocalização e número de janelas serão estabelecidos após provas técnicas e testes em aparelhos reais; não serão inventados antes das medições.

## 13. Riscos e provas técnicas obrigatórias

Antes de consolidar escolhas de implementação, o plano deverá incluir provas pequenas para:

1. **Câmera e sensores:** abrir CameraX, obter frames com timestamps e metadados, receber leituras de giroscópio/acelerômetro e encerrar/reiniciar sem vazamento ou disputa da câmera.
2. **Visual-Inertial SLAM:** avaliar pelo menos um motor candidato em Android/NDK, verificando licença, calibração, sincronização câmera-IMU, pose em tempo real, mapa persistente e relocalização após encerrar e reabrir a sessão.
3. **Persistência/relocalização:** mapear um cômodo, fechar a sessão, retornar mais tarde e medir se o mapa é reconhecido e se as poses de teste são recuperadas. Repetir sob mudanças moderadas de iluminação e posição de início.
4. **Renderização:** apresentar o fundo da câmera e um objeto 3D em pose estimada pelo rastreador, incluindo pausa/retomada e perda/reaquisição de tracking.
5. **Hand-frame handoff:** entregar frames ao MediaPipe por uma fila limitada, com orientação/timestamp corretos, sem bloquear SLAM ou renderização.
6. **WebView espacial:** renderizar uma WebView como conteúdo de janela 3D e mapear interação com precisão aceitável; a WebView não se torna textura interativa automaticamente.
7. **Recursos:** medir custo simultâneo de câmera, SLAM, MediaPipe, renderizador e duas ou mais WebViews em aparelho físico.

Se nenhum motor candidato cumprir os requisitos de licença, Android/NDK, persistência e desempenho, interromper a expansão do produto e rever a estratégia de rastreamento antes de construir as janelas dependentes. Filament também permanece provisório até a prova de composição e input WebView.

## 14. Estrutura de módulos proposta

A separação física em módulos Gradle será decidida no plano, evitando modularização prematura. A separação lógica inicial será:

- `app`: inicialização, navegação e ciclo de vida.
- `camera`: captura CameraX e ciclo de vida dos sensores.
- `tracking`: interface e implementação Visual-Inertial SLAM, mapas e relocalização.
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
- Experiência espacial persistente como prioridade, sem dependência obrigatória do ARCore.
- Aplicativo independente, sem PC, spacedesk ou tela externa.
- Layout misto: janelas livres e organização semelhante a monitores.
- Gestos iniciais: pinça para mover, indicador para selecionar/interagir, mão aberta para criar janela.
- GitHub e GitHub Actions como fluxo de desenvolvimento/build.

### Propostas técnicas deste documento, sujeitas à revisão
- Visual-Inertial SLAM próprio do produto, com motor ainda sujeito a prova técnica.
- CameraX como fonte de frames e Android Sensor API para medições inerciais.
- MediaPipe Hand Landmarker para reconhecimento local.
- Filament como candidato de renderização 3D, condicionado à prova técnica.
- CameraX e Android Sensor API como captura/sensores; motor SLAM ainda não selecionado.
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

**Próximo gate:** revisão e aprovação deste documento pelo responsável pelo projeto. A arquitetura revisada substitui o desenho anterior baseado em ARCore. A escolha final do motor SLAM permanece condicionada às provas técnicas descritas neste documento.
