# DevConnect API

## Database and startup

The application uses PostgreSQL and Hibernate schema updates. Create a local database named `devconnect`, then start with:

```sh
export DEVCONNECT_DB_URL=jdbc:postgresql://localhost:5432/devconnect
export DEVCONNECT_DB_USERNAME=your_local_database_user
export DEVCONNECT_DB_PASSWORD=your_local_database_password
./mvnw spring-boot:run
```

Database credentials are supplied through environment variables and are not stored in this repository. Java 21 and Maven (or the included Maven wrapper) are required.

## API endpoints

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/v1/developers` | List developer DTOs |
| GET | `/api/v1/developers/{id}` | Retrieve a developer |
| GET | `/api/v1/developers/search?skill={name}` | Search developers by skill name (case-insensitive) |
| POST | `/api/v1/developers` | Create a developer |
| PUT | `/api/v1/developers/{id}` | Replace all editable developer fields |
| PATCH | `/api/v1/developers/{id}` | Partially update a developer |
| GET | `/api/v1/projects` | List project DTOs |
| GET | `/api/v1/projects/{projectId}` | Retrieve a project |
| GET | `/api/v1/projects/search?skill={name}` | Search projects by skill (case-insensitive) |
| GET | `/api/v1/projects/developer/{developerId}` | List projects owned or joined by a developer |
| POST | `/api/v1/projects` | Create a project |
| PUT | `/api/v1/projects/{projectId}` | Replace all editable project fields |
| PATCH | `/api/v1/projects/{projectId}` | Partially update a project |

Developer request fields are `name`, `email`, `phoneNumber`, `bio`, `city`, `skills` (skill-name array), `linkedInUrl`, `githubUrl`, and `yearsOfExperience`. Developer responses additionally include the server-generated `id`, `createdAt`, and `updatedAt`.

Project request fields are `projectTitle`, `projectDescription`, `skills` (string array), `ownerId`, `memberIds`, and `gitHubUrl`. Project responses additionally include the generated `projectId` and `projectCreatedAt`. Related developers are represented only by IDs.

PUT requires the complete editable field set. PATCH accepts only fields supplied in its JSON object: omitted fields remain unchanged; explicit `null` clears nullable fields (`city`, profile links, experience, skills, project skills, member IDs, and GitHub URL). Required fields and project `ownerId` cannot be set to null. Duplicate developer email addresses or phone numbers return `409 Conflict`; missing resources return `404`. Empty list/search results return `200` with an empty array.

## Verification

Run `./mvnw test` after setting the database environment variables above. Check create/read/list/PUT/PATCH behavior for both modules, skill searches (matching and nonmatching), project lookup by developer ID, missing IDs, duplicate developer contacts, and persistence after an application restart using an API client such as Postman.

No live database/API-client verification was available during this code change; verify the request flows locally before submission.
