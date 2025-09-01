# build stage
FROM node:20-alpine AS builder
WORKDIR /app

# 先複製 package.json + package-lock.json
COPY package*.json ./
RUN npm install

# 複製專案檔案
COPY . .

# 建構 Next.js
RUN npm run build

# production stage
FROM node:18-alpine AS runner
WORKDIR /app
ENV NODE_ENV=production

# 複製必要檔案
COPY --from=builder /app/package*.json ./
COPY --from=builder /app/public ./public
COPY --from=builder /app/.next ./.next
COPY --from=builder /app/node_modules ./node_modules
COPY postcss.config.js tailwind.config.js ./

# EXPOSE $PORT
CMD ["npx", "next", "start"]
