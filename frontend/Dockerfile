FROM node:18

WORKDIR /app

COPY package*.json ./

RUN npm install

COPY . .

RUN npm run build

EXPOSE 3006

CMD ["npm", "run", "preview", "--", "--port", "3006", "--host"]