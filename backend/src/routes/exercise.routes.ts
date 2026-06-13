import { Router } from 'express';
import { getCatalog, getCatalogById } from '../controllers/exercise.controller';
import { authenticate } from '../middleware/auth.middleware';
import { validate } from '../middleware/validate.middleware';
import { catalogQuerySchema, catalogIdParamSchema } from '../schemas/exercise.schema';

const router = Router();

router.use(authenticate);

router.get('/', validate({ query: catalogQuerySchema }), getCatalog);
router.get('/:id', validate({ params: catalogIdParamSchema }), getCatalogById);

export default router;
