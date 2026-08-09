FROM node:24-bookworm-slim AS build
ENV PNPM_HOME=/pnpm
ENV PATH=$PNPM_HOME:$PATH
RUN corepack enable && corepack prepare pnpm@11.16.0 --activate
WORKDIR /workspace
COPY package.json pnpm-lock.yaml pnpm-workspace.yaml .npmrc ./
RUN pnpm install --frozen-lockfile
COPY . .
ARG NEXT_PUBLIC_TRANSACTION_API_URL=http://localhost:8081
ARG NEXT_PUBLIC_MARKET_API_URL=http://localhost:8082
ARG NEXT_PUBLIC_ANALYTICS_API_URL=http://localhost:8083
ARG NEXT_PUBLIC_PORTFOLIO_ID=11111111-1111-1111-1111-111111111111
ENV NEXT_PUBLIC_TRANSACTION_API_URL=$NEXT_PUBLIC_TRANSACTION_API_URL \
    NEXT_PUBLIC_MARKET_API_URL=$NEXT_PUBLIC_MARKET_API_URL \
    NEXT_PUBLIC_ANALYTICS_API_URL=$NEXT_PUBLIC_ANALYTICS_API_URL \
    NEXT_PUBLIC_PORTFOLIO_ID=$NEXT_PUBLIC_PORTFOLIO_ID
RUN pnpm run build

FROM node:24-bookworm-slim
ENV PNPM_HOME=/pnpm \
    PATH=/pnpm:$PATH \
    NODE_ENV=production \
    PORT=3000 \
    WRANGLER_LOG_PATH=/app/.wrangler/wrangler.log
RUN corepack enable && corepack prepare pnpm@11.16.0 --activate \
    && useradd --system --uid 10001 --create-home appuser
WORKDIR /app
RUN mkdir -p /app/.wrangler && chown -R appuser:appuser /app
COPY --from=build --chown=appuser:appuser /workspace/package.json /workspace/pnpm-lock.yaml ./
COPY --from=build --chown=appuser:appuser /workspace/node_modules ./node_modules
COPY --from=build --chown=appuser:appuser /workspace/dist ./dist
COPY --from=build --chown=appuser:appuser /workspace/public ./public
USER appuser
EXPOSE 3000
CMD ["node", "node_modules/vinext/dist/cli.js", "start"]
