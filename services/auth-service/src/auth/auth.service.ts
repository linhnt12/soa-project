import {
  BadRequestException,
  HttpException,
  HttpStatus,
  Injectable,
} from '@nestjs/common';
import { JwtService } from '@nestjs/jwt';
import * as jwt from 'jsonwebtoken';
import { LoginDto } from './dto/login.dto';
import { InjectRepository } from '@nestjs/typeorm';
import { User } from './user.entity';
import { Repository } from 'typeorm';
import { RegisterDto } from './dto/register.dto';

@Injectable()
export class AuthService {
  constructor(
    private jwtService: JwtService,
    @InjectRepository(User)
    private readonly userRepo: Repository<User>,
  ) {}

  async register(registerDto: RegisterDto) {
    const { username, password, email, phone, address } = registerDto;

    const existing = await this.userRepo.findOne({ where: { username } });
    if (existing) {
      throw new BadRequestException('Username already exists!');
    }

    // const hashedPassword = await bcrypt.hash(password, 10);
    const newUser = this.userRepo.create({
      username,
      password: password,
      email,
      phone,
      address,
    });

    return this.userRepo.save(newUser);
  }

  async login(requestData: LoginDto) {
    const user = await this.userRepo.findOneBy({
      username: requestData.username,
      password: requestData.password,
    });
    if (user) {
      const payload = {
        id: user.id,
        username: user.username,
        email: user.email,
        phone: user.phone,
        address: user.address,
      };
      const token = this.jwtService.sign(payload);
      return token;
    }
    throw new HttpException('UNAUTHORIZED', HttpStatus.UNAUTHORIZED);
  }

  validateToken(token: string) {
    try {
      const decoded = jwt.verify(token, process.env.JWT_SECRET);
      return { valid: true, user: decoded };
    } catch (e) {
      return { valid: false };
    }
  }

  async findUserByUserName(username: string) {
    const user = await this.userRepo.findOneBy({ username });
    return user;
  }q
}
