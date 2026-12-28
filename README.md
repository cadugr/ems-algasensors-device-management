# 📡 AlgaSensors – Device Management

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.3-6DB33F?logo=springboot&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-8.14.3-02303A?logo=gradle&logoColor=white)
![H2](https://img.shields.io/badge/H2-2.3.232-1021FF)

Microsserviço responsável pela **gestão de sensores** da plataforma AlgaSensors: cadastro, consulta, atualização, remoção, ativação e desativação.

## 📑 Sumário

- [💼 Contexto de negócio](#-contexto-de-negócio)
- [🏗️ Papel na arquitetura](#️-papel-na-arquitetura)
- [🛠️ Tecnologias](#️-tecnologias)
- [✅ Pré-requisitos](#-pré-requisitos)
- [📥 Como baixar](#-como-baixar)
- [🔨 Como compilar](#-como-compilar)
- [🚀 Como executar](#-como-executar)
- [🔌 Endpoints](#-endpoints)
- [🗄️ Banco de dados](#️-banco-de-dados)
- [🧪 Testes](#-testes)
- [📂 Estrutura do projeto](#-estrutura-do-projeto)

## 💼 Contexto de negócio

A AlgaSensors monitora sensores de temperatura de tecnologias diferentes. Antes da plataforma, cada sensor precisava ser acessado e configurado individualmente, o que era trabalhoso e sujeito a erros.

Este serviço atende à capacidade de negócio **Gestão de Sensores**. Ele centraliza o cadastro de todos os dispositivos, independentemente da tecnologia de cada um.

**Regras principais:**

- 🆔 Cada sensor recebe um identificador único do tipo [TSID](https://github.com/vladmihalcea/hypersistence-tsid), gerado pelo serviço.
- 💤 Todo sensor é cadastrado **desativado** e precisa ser ativado explicitamente.
- 📝 Nome, IP, localização, protocolo e modelo são obrigatórios no cadastro e na atualização.
- 🔒 A atualização dos dados não altera o estado de ativação, que tem endpoints próprios.
- 📈 Ativar um sensor ativa também o seu monitoramento. Desativar ou remover o sensor desativa o monitoramento.

## 🏗️ Papel na arquitetura

O AlgaSensors é composto por três microsserviços:

| Serviço | Responsabilidade | Porta |
|---|---|---|
| 📡 **Device Management** (este) | Cadastro e gestão dos sensores | `8080` |
| ⚙️ [Temperature Processing](https://github.com/cadugr/ems-algasensors-temperature-processing) | Recebimento das temperaturas enviadas pelos sensores | `8081` |
| 📈 [Temperature Monitoring](https://github.com/cadugr/ems-algasensors-temperature-monitoring) | Histórico, monitoramento e alertas de temperatura | `8082` |

```mermaid
flowchart LR
    C([Cliente]) -->|HTTP / REST| DM[📡 Device Management]
    DM --> DB[(Banco de dados)]
    DM -->|HTTP: ativar, desativar e consultar monitoramento| TM[📈 Temperature Monitoring]
    TP[⚙️ Temperature Processing] -->|Leituras, via RabbitMQ| TM
```

### 🔗 Integração com o Temperature Monitoring

O serviço é chamado em `http://localhost:8082`, com limite de 3 segundos para conectar e de 5 segundos para receber a resposta.

| Operação neste serviço | Chamada ao Temperature Monitoring |
|---|---|
| Ativar um sensor | `PUT /api/sensors/{sensorId}/monitoring/enable` |
| Desativar ou remover um sensor | `DELETE /api/sensors/{sensorId}/monitoring/enable` |
| Consultar os detalhes de um sensor | `GET /api/sensors/{sensorId}/monitoring` |

As demais operações não dependem dele.

📘 Para a visão completa, consulte o [Design Doc e o diagrama da arquitetura](https://github.com/cadugr/algasensors-platform/tree/main/docs), no repositório principal.

## 🛠️ Tecnologias

| Tecnologia | Uso |
|---|---|
| ☕ Java 21 | Linguagem |
| 🍃 Spring Boot 3.4.3 | Base da aplicação |
| 🌐 Spring Web | API REST e chamadas HTTP a outros serviços, com `RestClient` |
| 💾 Spring Data JPA e Hibernate | Persistência |
| ✔️ Bean Validation | Validação dos dados de entrada |
| 🗄️ H2 | Banco de dados em arquivo, para desenvolvimento |
| 🆔 Hypersistence TSID | Geração dos identificadores |
| 🧰 Lombok | Redução de código repetitivo |
| 🐘 Gradle 8.14.3 (wrapper) | Build |
| 🧪 JUnit 5, AssertJ e MockMvc | Testes |

## ✅ Pré-requisitos

- **JDK 21**
- **Git**

Não é preciso instalar o Gradle nem o banco de dados: o wrapper baixa o Gradle, e o H2 roda junto com a aplicação.

> ⚠️ O Gradle 8.14.3 não é compatível com o Java 25. Se ele for o padrão da sua máquina, aponte o `JAVA_HOME` para o JDK 21.

## 📥 Como baixar

**Somente este serviço:**

```bash
git clone https://github.com/cadugr/ems-algasensors-device-management.git
cd ems-algasensors-device-management
```

**Plataforma completa, com os três serviços** (os submodules usam SSH, então é preciso ter uma chave cadastrada no GitHub):

```bash
git clone --recurse-submodules git@github.com:cadugr/algasensors-platform.git
cd algasensors-platform/microservices/device-management
```

## 🔨 Como compilar

```bash
./gradlew build
```

O comando compila, roda os testes e gera o `.jar` em `build/libs`. No Windows, use `gradlew.bat` no lugar de `./gradlew`.

> 💡 Pare a aplicação antes do build: um dos testes abre o mesmo arquivo de banco, que só aceita um processo por vez.

## 🚀 Como executar

**Pelo Gradle:**

```bash
./gradlew bootRun
```

**Pelo `.jar`, depois do build:**

```bash
java -jar build/libs/device-management-0.0.1-SNAPSHOT.jar
```

**Pelo IntelliJ IDEA:** use a configuração `DeviceManagementApplication`, já incluída na pasta `.run`.

> 💡 Para ativar, desativar, remover ou consultar os detalhes de um sensor, o [Temperature Monitoring](https://github.com/cadugr/ems-algasensors-temperature-monitoring) também precisa estar rodando, na porta `8082`. Este serviço não usa o RabbitMQ, mas o Temperature Monitoring precisa dele. O README do [repositório principal](https://github.com/cadugr/algasensors-platform#readme) mostra como iniciar tudo.

A API fica disponível em `http://localhost:8080/api/sensors`. Para usar outra porta, defina a variável `SERVER_PORT`:

```bash
SERVER_PORT=9090 ./gradlew bootRun
```

## 🔌 Endpoints

| Método | Caminho | Descrição | Sucesso |
|---|---|---|---|
| `POST` | `/api/sensors` | Cadastra um sensor | `201` |
| `GET` | `/api/sensors` | Lista os sensores, com paginação | `200` |
| `GET` | `/api/sensors/{sensorId}` | Consulta um sensor | `200` |
| `GET` | `/api/sensors/{sensorId}/detail` | Consulta um sensor junto com o seu monitoramento | `200` |
| `PUT` | `/api/sensors/{sensorId}` | Atualiza os dados de um sensor | `200` |
| `DELETE` | `/api/sensors/{sensorId}` | Remove um sensor | `204` |
| `PUT` | `/api/sensors/{sensorId}/enable` | Ativa um sensor | `204` |
| `DELETE` | `/api/sensors/{sensorId}/enable` | Desativa um sensor | `204` |

**Respostas de erro:**

- `400`: campo obrigatório ausente ou identificador em formato inválido.
- `404`: sensor não encontrado.
- `502`: o Temperature Monitoring respondeu com erro. Isso inclui ativar um sensor cujo monitoramento já está ativo.
- `504`: o Temperature Monitoring está fora do ar ou demorou demais para responder. Isso inclui desativar ou remover um sensor cujo monitoramento já está desativado, por causa de uma lentidão simulada naquele serviço.

> ⚠️ Ao ativar, desativar ou remover, a mudança no sensor é gravada antes da chamada ao Temperature Monitoring. Por isso, ela permanece mesmo quando a resposta é `502` ou `504`.

### 💬 Exemplos

Cadastrar um sensor:

```bash
curl -X POST http://localhost:8080/api/sensors \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Sensor da câmara fria",
    "ip": "192.168.0.10",
    "location": "Galpão 1",
    "protocol": "HTTP",
    "model": "X1"
  }'
```

Resposta:

```json
{
  "id": "0SMA7Z97FMWMZ",
  "name": "Sensor da câmara fria",
  "ip": "192.168.0.10",
  "location": "Galpão 1",
  "protocol": "HTTP",
  "model": "X1",
  "enabled": false
}
```

Ativar o sensor, usando o `id` recebido no cadastro:

```bash
curl -X PUT http://localhost:8080/api/sensors/0SMA7Z97FMWMZ/enable
```

Consultar o sensor com o monitoramento:

```bash
curl http://localhost:8080/api/sensors/0SMA7Z97FMWMZ/detail
```

Resposta:

```json
{
  "sensor": {
    "id": "0SMA7Z97FMWMZ",
    "name": "Sensor da câmara fria",
    "ip": "192.168.0.10",
    "location": "Galpão 1",
    "protocol": "HTTP",
    "model": "X1",
    "enabled": true
  },
  "monitoring": {
    "id": "0SMA7Z97FMWMZ",
    "lastTemperature": null,
    "updatedAt": null,
    "enabled": true
  }
}
```

Listar com paginação e ordenação (o padrão é de 10 itens por página):

```bash
curl "http://localhost:8080/api/sensors?page=0&size=5&sort=name,asc"
```

## 🗄️ Banco de dados

Em desenvolvimento, os dados ficam em um arquivo H2 na pasta do usuário: `~/algasensors-device-management-db.mv.db`. Eles são mantidos entre as execuções, e o Hibernate cria e atualiza as tabelas ao iniciar.

Com a aplicação rodando, o console do H2 fica em `http://localhost:8080/h2-console`:

| Campo | Valor |
|---|---|
| JDBC URL | `jdbc:h2:file:~/algasensors-device-management-db` |
| Usuário e senha | Definidos em [`application.yml`](src/main/resources/application.yml) |

> ⚠️ Esta configuração serve só para desenvolvimento: o console aceita acesso remoto e a senha está no repositório. O Design Doc sugere o PostgreSQL como banco do serviço.

## 🧪 Testes

```bash
./gradlew test
```

O relatório é gerado em `build/reports/tests/test/index.html`. As chamadas ao Temperature Monitoring são simuladas, então ele não precisa estar rodando.

## 📂 Estrutura do projeto

```text
src/main/java/com/cadugr/algasensors/device/management
├── api
│   ├── client        # Chamadas ao Temperature Monitoring
│   ├── config        # Conversão do TSID e tratamento de erros da API
│   ├── controller    # Endpoints REST
│   └── model         # Dados de entrada e saída da API
├── common            # Geração de identificadores
└── domain
    ├── model         # Entidade Sensor e seu identificador
    └── repository    # Acesso ao banco de dados
```
