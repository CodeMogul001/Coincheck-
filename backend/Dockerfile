FROM node:20-alpine
WORKDIR /app
COPY package.json coingecko-proxy.mjs server.mjs ./
ENV PORT=8080
EXPOSE 8080
CMD ["node", "server.mjs"]
