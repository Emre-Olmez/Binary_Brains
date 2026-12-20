FROM mcr.microsoft.com/dotnet/sdk:10.0.405@sha256:75e4e163eab3277548a21815b44d3ac4aef3ecfd86150ab7543ba9074555dc2e
ENV DOTNET_CLI_TELEMETRY_OPTOUT=1 DOTNET_NOLOGO=1
WORKDIR /src/backend
COPY backend/global.json backend/Directory.Packages.props backend/BinaryBrains.slnx ./
COPY backend/Api/Api.csproj backend/Api/packages.lock.json ./Api/
COPY tests/api/Api.Tests.csproj tests/api/Directory.Packages.props tests/api/packages.lock.json ../tests/api/
RUN dotnet restore --locked-mode
COPY backend/Api/ Api/
COPY tests/api/ ../tests/api/
RUN dotnet build -c Release --no-restore
