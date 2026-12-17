# Multi-stage Dockerfile for event-ticketing-web (React 19 + Vite -> Nginx)
FROM node:22-alpine AS builder
WORKDIR /app

ARG VITE_EVENT_API_URL=http://localhost:8081
ARG VITE_BOOKING_API_URL=http://localhost:8082
ARG VITE_PAYMENT_API_URL=http://localhost:8083
ARG VITE_NOTIFICATION_API_URL=http://localhost:8084

ENV VITE_EVENT_API_URL=$VITE_EVENT_API_URL
ENV VITE_BOOKING_API_URL=$VITE_BOOKING_API_URL
ENV VITE_PAYMENT_API_URL=$VITE_PAYMENT_API_URL
ENV VITE_NOTIFICATION_API_URL=$VITE_NOTIFICATION_API_URL

COPY package*.json ./
RUN npm install
COPY . .
RUN npm run build

FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /app/dist /usr/share/nginx/html
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
